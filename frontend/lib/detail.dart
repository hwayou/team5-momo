part of 'main.dart';

class PostPage extends StatefulWidget {
  const PostPage(
      {required this.id,
      required this.profile,
      required this.saved,
      super.key});
  final int id;
  final RowData profile;
  final bool saved;
  @override
  State<PostPage> createState() => _PostPageState();
}

class _PostPageState extends State<PostPage> {
  late Future<dynamic> data = api(path);
  String get path => 'posts/${widget.id}';
  late bool saved = widget.saved;
  bool busy = false;
  bool canEdit(dynamic author) =>
      widget.profile['ACCOUNT_ROLE'] == 'ADMIN' ||
      widget.profile['MEMBER_ID'] == author;
  void reload() => setState(() => data = api(path));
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

  Future<void> change(String route, String method, Map<String, dynamic>? body,
      String message) async {
    await api(route, method: method, body: body);
    if (mounted) {
      reload();
      notice(context, message);
    }
  }

  Future<void> comment([RowData? parent]) async {
    final q = await ask(context, parent == null ? '댓글 작성' : '답글 작성',
        [Entry('body', '내용', multiline: true)],
        action: '등록');
    if (q != null)
      await change(
          '$path/comments',
          'POST',
          {
            'body': q['body'],
            if (parent != null) 'parentId': int.parse(parent['COMMENT_ID'])
          },
          '등록했습니다.');
  }

  Future<void> edit(RowData post) async {
    final q = await ask(context, '게시글 수정', [
      Entry('title', '제목', value: post['TITLE']),
      Entry('body', '본문', value: post['BODY'], multiline: true),
      Entry('visibility', '공개 여부',
          value: post['VISIBILITY'], options: {'VISIBLE': '공개', 'HIDDEN': '숨김'})
    ]);
    if (q != null)
      await change(
          path,
          'PUT',
          {
            'title': q['title'],
            'body': q['body'],
            'visible': q['visibility'] == 'VISIBLE'
          },
          '수정했습니다.');
  }

  Future<void> remove(String route, String label) async {
    final answer = await ask(context, '$label 삭제', [],
        description: '삭제한 내용은 복구할 수 없습니다.', action: '삭제');
    if (answer == null) return;
    await api(route, method: 'DELETE');
    if (!mounted) return;
    if (route == path) {
      Navigator.pop(context);
      return;
    }
    reload();
  }

  Widget button(String label, Future<void> Function() fn) =>
      TextButton(onPressed: busy ? null : () => run(fn), child: Text(label));
  @override
  Widget build(BuildContext context) => Scaffold(
      appBar: AppBar(title: const Text('동네 이야기')),
      body: Center(
          child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 720),
              child: FutureBuilder(
                  future: data,
                  builder: (context, s) {
                    if (!s.hasData && s.connectionState != ConnectionState.done)
                      return const Center(child: CircularProgressIndicator());
                    if (s.hasError)
                      return Center(
                          child: TextButton(
                              onPressed: reload,
                              child: Text('${s.error} 다시 시도')));
                    final post = rows(s.data['post']).first,
                        attachments = rows(s.data['attachments']),
                        comments = rows(s.data['comments']);
                    final owner = canEdit(post['AUTHOR_ID']);
                    final myReaction = post['MY_REACTION'];
                    final canReact =
                        !busy && s.connectionState == ConnectionState.done;
                    void react(String type) => run(() => change(
                        '$path/reaction',
                        'PUT',
                        {'type': type},
                        type == 'CANCEL' ? '반응을 취소했습니다.' : '반응을 남겼습니다.'));
                    return ListView(
                        padding: const EdgeInsets.all(18),
                        children: [
                          Row(children: [
                            _AnimalAvatar(
                                index: int.parse(post['AUTHOR_ID']), size: 44),
                            const SizedBox(width: 12),
                            Expanded(
                                child: Text(
                                    "회원 ${post['AUTHOR_ID']} · ${post['CREATED_AT']}",
                                    style:
                                        const TextStyle(color: _protoTextMute)))
                          ]),
                          const SizedBox(height: 20),
                          Text(post['TITLE'],
                              style: const TextStyle(
                                  fontSize: 24, fontWeight: FontWeight.w900)),
                          const SizedBox(height: 12),
                          SelectableText(post['BODY']),
                          for (final a in attachments) ...[
                            if (a['MEDIA_TYPE'] == 'image')
                              _PostPhoto(url: a['FILE_URL']),
                            ListTile(
                                title: Text(a['MEDIA_TYPE'] == 'image'
                                    ? '첨부 이미지'
                                    : '첨부 영상'),
                                subtitle: a['MEDIA_TYPE'] == 'image'
                                    ? null
                                    : Text(a['FILE_URL']),
                                onTap: () {
                                  final String url = a['FILE_URL'];
                                  final uri = url.startsWith('/seed-media/')
                                      ? Uri.base.resolve(url)
                                      : Uri.tryParse(url);
                                  if (uri != null &&
                                      ['http', 'https'].contains(uri.scheme))
                                    web.window.open(uri.toString(), '_blank',
                                        'noopener,noreferrer');
                                },
                                trailing: owner
                                    ? button(
                                        '첨부 삭제',
                                        () => remove(
                                            '$path/attachments/${a['ATTACHMENT_NO']}',
                                            '첨부'))
                                    : null),
                          ],
                          if (owner)
                            Wrap(children: [
                              button('글 수정', () => edit(post)),
                              button('첨부 추가', () async {
                                final q = await ask(
                                    context,
                                    '첨부 추가',
                                    [
                                      Entry('url', 'URL'),
                                      Entry('media', '유형',
                                          value: 'image',
                                          options: {
                                            'image': '이미지',
                                            'video': '영상'
                                          })
                                    ],
                                    action: '추가');
                                if (q != null)
                                  await change('$path/attachments', 'POST', q,
                                      '첨부했습니다.');
                              }),
                              button('글 삭제', () => remove(path, '게시글'))
                            ]),
                          const Divider(),
                          Wrap(
                              spacing: 6,
                              crossAxisAlignment: WrapCrossAlignment.center,
                              children: [
                                for (final entry in {
                                  'LIKE': "공감 ${post['LIKE_COUNT']}개",
                                  'DISLIKE': '비공감'
                                }.entries)
                                  FilterChip(
                                      label: Text(entry.value),
                                      selected: myReaction == entry.key,
                                      onSelected: canReact
                                          ? (selected) => react(
                                              selected ? entry.key : 'CANCEL')
                                          : null),
                                TextButton(
                                    onPressed: canReact && myReaction != null
                                        ? () => react('CANCEL')
                                        : null,
                                    child: const Text('반응 취소')),
                                button(saved ? '저장 취소' : '저장', () async {
                                  await api('$path/save',
                                      method: 'PUT', body: {'saved': !saved});
                                  if (mounted) setState(() => saved = !saved);
                                }),
                              ]),
                          const Divider(),
                          Row(children: [
                            Expanded(
                                child: Text('댓글 ${comments.length}',
                                    style: const TextStyle(
                                        fontWeight: FontWeight.bold,
                                        fontSize: 18))),
                            button('댓글 작성', () => comment())
                          ]),
                          for (final c in comments)
                            Padding(
                                padding: EdgeInsets.only(
                                    left: c['PARENT_COMMENT_ID'] == null
                                        ? 0
                                        : 24),
                                child: ListTile(
                                    contentPadding: EdgeInsets.zero,
                                    title: Text(c['BODY']),
                                    subtitle: Text("회원 ${c['AUTHOR_ID']}"),
                                    trailing: Wrap(children: [
                                      if (c['PARENT_COMMENT_ID'] == null)
                                        button('답글', () => comment(c)),
                                      if (canEdit(c['AUTHOR_ID']))
                                        button(
                                            '삭제',
                                            () => remove(
                                                "comments/${c['COMMENT_ID']}",
                                                '댓글'))
                                    ]))),
                        ]);
                  }))));
}
