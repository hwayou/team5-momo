part of 'main.dart';

class Entry {
  Entry(this.key, this.label,
      {this.value = '',
      this.secret = false,
      this.multiline = false,
      this.options});
  final String key, label, value;
  final bool secret, multiline;
  final Map<String, String>? options;
}

Future<Map<String, String>?> ask(
    BuildContext context, String title, List<Entry> entries,
    {String action = '저장', String? description}) async {
  final values = {for (final f in entries) f.key: f.value};
  return showDialog<Map<String, String>>(
      context: context,
      builder: (ctx) => AlertDialog(
              title: Text(title),
              content: SingleChildScrollView(
                  child: Column(mainAxisSize: MainAxisSize.min, children: [
                if (description != null)
                  Padding(
                      padding: const EdgeInsets.only(bottom: 12),
                      child: Text(description)),
                for (final f in entries)
                  Padding(
                      padding: const EdgeInsets.only(top: 10),
                      child: f.options == null
                          ? TextFormField(
                              initialValue: f.value,
                              obscureText: f.secret,
                              maxLines: f.multiline ? 4 : 1,
                              decoration: InputDecoration(labelText: f.label),
                              onChanged: (v) => values[f.key] = v)
                          : DropdownButtonFormField<String>(
                              initialValue: f.value,
                              decoration: InputDecoration(labelText: f.label),
                              isExpanded: true,
                              items: [
                                for (final e in f.options!.entries)
                                  DropdownMenuItem(
                                      value: e.key, child: Text(e.value))
                              ],
                              onChanged: (s) => values[f.key] = s!)),
              ])),
              actions: [
                TextButton(
                    onPressed: () => Navigator.pop(ctx),
                    child: const Text('취소')),
                FilledButton(
                    onPressed: () => Navigator.pop(ctx, values),
                    child: Text(action))
              ]));
}

class HomePage extends StatefulWidget {
  const HomePage({required this.initial, required this.onEnd, super.key});
  final RowData initial;
  final VoidCallback onEnd;
  @override
  State<HomePage> createState() => _HomePageState();
}

class _HomePageState extends State<HomePage> {
  late RowData activity = widget.initial;
  RowData get profile => rows(activity['profile']).first;
  bool get isAdmin => profile['ACCOUNT_ROLE'] == 'ADMIN';
  late _PrototypeTab tab = isAdmin ? _PrototypeTab.admin : _PrototypeTab.feed;
  List<FeedPost> posts = [];
  Map<int, String> places = {};
  String? error;
  String filter = '';
  bool loading = true, busy = false;
  final scroll = ScrollController();
  static const pageSize = 10;
  bool hasMore = false, appending = false, refreshing = false, armed = false;
  int generation = 0;
  int? dragPointer;
  double pull = 0;

  @override
  void dispose() {
    scroll.dispose();
    super.dispose();
  }

  Future<List<FeedPost>> pageAfter([String? cursor]) async {
    final query = Uri(path: 'feed', queryParameters: {
      if (filter.isNotEmpty) 'search': filter,
      if (cursor != null) 'cursor': cursor,
    });
    final data = await api(query.toString());
    return [for (final row in data) FeedPost.fromJson(row)];
  }

  void trackPull(PointerMoveEvent event) {
    if (dragPointer != event.pointer ||
        appending ||
        refreshing ||
        !hasMore ||
        !scroll.hasClients) return;
    pull = scroll.position.extentAfter <= 1
        ? (pull - event.delta.dy).clamp(0.0, 1000.0)
        : 0;
    if (armed != (pull >= 40)) setState(() => armed = pull >= 40);
  }

  void finishPull(int pointer, {required bool released}) {
    if (dragPointer != pointer) return;
    final load = released &&
        armed &&
        scroll.hasClients &&
        scroll.position.extentAfter <= 1;
    dragPointer = null;
    pull = 0;
    if (armed) setState(() => armed = false);
    if (load) appendPage();
  }

  Future<void> appendPage() async {
    if (appending || refreshing || !hasMore || posts.isEmpty) return;
    final current = generation;
    setState(() => appending = true);
    try {
      final next = await pageAfter(posts.last.cursor);
      if (!mounted || current != generation) return;
      setState(() {
        posts.addAll(next);
        hasMore = next.length == pageSize;
      });
    } catch (e) {
      if (mounted && current == generation) notice(context, e.toString());
    } finally {
      if (mounted && current == generation) setState(() => appending = false);
    }
  }

  @override
  void initState() {
    super.initState();
    reload();
  }

  Future<void> reload() async {
    final current = ++generation;
    setState(() {
      refreshing = true;
      appending = false;
      armed = false;
      dragPointer = null;
      pull = 0;
    });
    try {
      final data =
          await Future.wait([api('me/activity'), pageAfter(), regions()]);
      if (!mounted || current != generation) return;
      if (scroll.hasClients) scroll.jumpTo(0);
      setState(() {
        refreshing = false;
        activity = data[0];
        posts = data[1] as List<FeedPost>;
        hasMore = posts.length == pageSize;
        places = data[2];
        loading = false;
        error = null;
      });
    } catch (e) {
      if (!mounted || current != generation) return;
      refreshing = false;
      if (e is ApiError && e.status == 401) {
        widget.onEnd();
        return;
      }
      setState(() {
        loading = false;
        error = e.toString();
      });
    }
  }

  Future<void> run(Future<void> Function() fn) async {
    if (busy) return;
    setState(() => busy = true);
    try {
      await fn();
    } catch (e) {
      if (mounted) notice(context, e.toString());
    } finally {
      if (mounted) setState(() => busy = false);
    }
  }

  Future<void> openPost(int id) async {
    await Navigator.push(
        context,
        MaterialPageRoute(
            builder: (_) => PostPage(
                id: id,
                profile: profile,
                saved: rows(activity['savedPosts'])
                    .any((r) => r['POST_ID'] == '$id'))));
    if (mounted) await reload();
  }

  Future<void> compose() async {
    final input = await ask(
        context,
        '동네에 글쓰기',
        [
          Entry('title', '제목'),
          Entry('body', '본문', multiline: true),
          Entry('url', '첨부 URL (선택)'),
          Entry('media', '첨부 유형',
              value: 'image', options: {'image': '이미지', 'video': '영상'})
        ],
        action: '게시');
    if (input == null) return;
    final post = await api('posts', method: 'POST', body: input);
    if (mounted) await openPost(post['postId']);
  }

  Future<void> settings(String which) async {
    if (which == 'logout') {
      await api('logout', method: 'POST');
      widget.onEnd();
      return;
    }
    if (which == 'region') {
      final data = await ask(context, '내 동네 변경', [
        Entry('region', '거주 지역',
            value: profile['REGION_ID'],
            options: places.map((k, v) => MapEntry('$k', v)))
      ]);
      if (data == null) return;
      await api('me/region',
          method: 'PUT', body: {'regionId': int.parse(data['region']!)});
    } else if (which == 'password') {
      final data = await ask(context, '비밀번호 변경', [
        Entry('oldPassword', '현재 비밀번호', secret: true),
        Entry('newPassword', '새 비밀번호', secret: true)
      ]);
      if (data == null) return;
      await api('me/password', method: 'PUT', body: data);
    } else {
      final data = await ask(
          context, '회원 탈퇴', [Entry('password', '현재 비밀번호', secret: true)],
          description:
              '계정과 작성한 글·댓글·반응·저장 기록을 삭제합니다. 삭제한 글과 댓글에 달린 답글도 함께 삭제됩니다.',
          action: '탈퇴 확정');
      if (data == null) return;
      await api('me', method: 'DELETE', body: data);
      widget.onEnd();
      return;
    }
    await reload();
    if (mounted) notice(context, '변경했습니다.');
  }

  Widget feed() {
    return Column(children: [
      _FeedHeader(
          locationLabel: places[int.tryParse(profile['REGION_ID'])] ?? '동네 피드',
          onRefresh: reload,
          onSearch: () async {
            final q = await ask(
                context, '동네 글 검색', [Entry('query', '제목', value: filter)],
                action: '검색');
            if (q != null && mounted) {
              filter = q['query']!.trim();
              await reload();
            }
          }),
      if (filter.isNotEmpty)
        InputChip(
            label: Text(filter),
            onDeleted: () {
              filter = '';
              reload();
            }),
      Expanded(
          child: posts.isEmpty
              ? const Center(child: Text('표시할 글이 없습니다.'))
              : RefreshIndicator(
                  onRefresh: reload,
                  child: Listener(
                      onPointerDown: (e) {
                        dragPointer ??= e.pointer;
                      },
                      onPointerMove: trackPull,
                      onPointerUp: (e) => finishPull(e.pointer, released: true),
                      onPointerCancel: (e) =>
                          finishPull(e.pointer, released: false),
                      child: ScrollConfiguration(
                          behavior: ScrollConfiguration.of(context).copyWith(
                              dragDevices: {
                                ...ScrollConfiguration.of(context).dragDevices,
                                PointerDeviceKind.mouse
                              }),
                          child: ListView.separated(
                              controller: scroll,
                              padding: const EdgeInsets.only(bottom: 150),
                              physics: const AlwaysScrollableScrollPhysics(),
                              itemCount: posts.length + (hasMore ? 1 : 0),
                              separatorBuilder: (_, __) =>
                                  const Divider(height: 1, color: _protoLine),
                              itemBuilder: (_, i) {
                                if (i == posts.length)
                                  return Padding(
                                      padding: const EdgeInsets.symmetric(
                                          vertical: 16),
                                      child: Center(
                                          child: Text(appending
                                              ? '불러오는 중…'
                                              : armed
                                                  ? '놓으면 더 보기'
                                                  : '위로 끌었다 놓으면 더 보기')));
                                final post = posts[i];
                                return _FeedPostTile(
                                    post: post,
                                    regionLabel: places[post.regionId] ??
                                        '지역 ${post.regionId}',
                                    onTap: () => openPost(post.id));
                              }))))),
    ]);
  }

  Widget myInfo() {
    Widget group(String title, String key, String field) {
      final items = rows(activity[key]);
      return ExpansionTile(title: Text('$title (${items.length})'), children: [
        for (final r in items)
          ListTile(
              title: Text(r[field] ?? ''),
              onTap: () => openPost(int.parse(r['POST_ID'])))
      ]);
    }

    return Column(children: [
      const _SimpleTopHeader(
          title: '내정보',
          subtitle: '프로필과 동네 설정',
          icon: Icons.person_outline_rounded),
      Expanded(
          child: ListView(
              padding: const EdgeInsets.fromLTRB(18, 18, 18, 100),
              children: [
            Card(
                child: Padding(
                    padding: const EdgeInsets.all(18),
                    child: Row(children: [
                      _AnimalAvatar(
                          index: int.parse(profile['MEMBER_ID']), size: 58),
                      const SizedBox(width: 14),
                      Expanded(
                          child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                            Text(profile['LOGIN_NAME'],
                                style: const TextStyle(
                                    fontSize: 20, fontWeight: FontWeight.w900)),
                            Text(places[int.tryParse(profile['REGION_ID'])] ??
                                '지역 ${profile['REGION_ID']}')
                          ]))
                    ]))),
            group('내 글', 'posts', 'TITLE'),
            group('내 댓글', 'comments', 'BODY'),
            group('저장함', 'savedPosts', 'TITLE'),
            for (final e in {
              'region': '내 동네 변경',
              'password': '비밀번호 변경',
              'logout': '로그아웃',
              if (!isAdmin) 'withdraw': '회원 탈퇴'
            }.entries)
              ListTile(
                  title: Text(e.value),
                  trailing: const Icon(Icons.chevron_right),
                  onTap: busy ? null : () => run(() => settings(e.key))),
          ]))
    ]);
  }

  @override
  Widget build(BuildContext context) => Material(
      color: Colors.white,
      child: Stack(children: [
        Positioned.fill(
            child: loading
                ? const Center(child: CircularProgressIndicator())
                : error != null
                    ? Center(
                        child: TextButton(
                            onPressed: reload, child: Text('$error 다시 시도')))
                    : switch (tab) {
                        _PrototypeTab.feed => feed(),
                        _PrototypeTab.me => myInfo(),
                        _PrototypeTab.admin => const AdminPage(),
                      }),
        if (tab == _PrototypeTab.feed && !loading)
          _ComposerFab(onPressed: () => run(compose)),
        _PrototypeTabBar(
            activeTab: tab,
            isAdmin: isAdmin,
            onSelect: (t) {
              setState(() => tab = t);
              if (t == _PrototypeTab.me) reload();
            }),
      ]));
}
