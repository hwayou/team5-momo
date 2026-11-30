part of 'main.dart';

class AdminPage extends StatefulWidget {
  const AdminPage({super.key});
  @override
  State<AdminPage> createState() => _AdminPageState();
}

class _AdminPageState extends State<AdminPage> {
  late Future<List<dynamic>> data =
      Future.wait([api('admin/members'), api('admin/reports')]);
  final value = TextEditingController(text: '2026-10-01');
  int report = 1;
  bool running = false;
  RowData? result;
  String? error;
  static const params = [
    ('시작일 (YYYY-MM-DD)', '2026-10-01'),
    ('지역 ID', '101'),
    ('최소 댓글 수', '1'),
    ('지역 ID (0은 전체)', '0'),
    ('첨부 유형 (image 또는 video)', 'image'),
    ('회원 ID', '1'),
    ('최소 공감 수', '1'),
    ('기준 지역 ID', '101'),
    ('시작일 (YYYY-MM-DD)', '2026-10-01'),
    ('지역 ID (0은 전체)', '0')
  ];
  @override
  void dispose() {
    value.dispose();
    super.dispose();
  }

  Future<void> submit() async {
    if (running) return;
    setState(() {
      running = true;
      error = null;
      result = null;
    });
    try {
      final r = await api(
          'admin/reports/$report?value=${Uri.encodeQueryComponent(value.text.trim())}');
      if (mounted) setState(() => result = r);
    } catch (e) {
      if (mounted) setState(() => error = e.toString());
    } finally {
      if (mounted) setState(() => running = false);
    }
  }

  Widget table(RowData data) {
    final cols = List<String>.from(data['columns']);
    final records = data['rows'] as List;
    const labels = {
      'MEMBER_ID': '회원 ID',
      'REGION_ID': '지역 ID',
      'LOGIN_NAME': '아이디',
      'ACCOUNT_ROLE': '권한',
      'POST_ID': '글 ID',
      'TITLE': '제목',
      'CREATED_TIME': '작성 시각',
      'AUTHOR_ID': '작성자 ID',
      'REGION_NAME': '지역명',
      'COMMENT_COUNT': '댓글 수',
      'LIKE_COUNT': '공감 수'
    };
    return Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
      Text('조회 결과 ${records.length}건'),
      if (records.isNotEmpty)
        SingleChildScrollView(
            scrollDirection: Axis.horizontal,
            child: DataTable(columnSpacing: 20, columns: [
              for (final col in cols)
                DataColumn(label: Text(labels[col] ?? col))
            ], rows: [
              for (final row in records)
                DataRow(cells: [
                  for (final cell in row)
                    DataCell(Text(cell?.toString() ?? '—'))
                ])
            ])),
    ]);
  }

  @override
  Widget build(BuildContext context) => Column(children: [
        const _SimpleTopHeader(
            title: '관리자 페이지',
            subtitle: '회원 목록과 조회 보고서',
            icon: Icons.assessment_outlined),
        Expanded(
            child: FutureBuilder(
                future: data,
                builder: (c, s) {
                  if (s.hasError)
                    return Center(
                        child: TextButton(
                            onPressed: () => setState(() => data = Future.wait(
                                [api('admin/members'), api('admin/reports')])),
                            child: Text('${s.error} 다시 시도')));
                  if (!s.hasData)
                    return const Center(child: CircularProgressIndicator());
                  final titles = List<String>.from(s.requireData[1]);
                  return ListView(
                      padding: const EdgeInsets.fromLTRB(18, 18, 18, 110),
                      children: [
                        ExpansionTile(
                            title: Text(
                                "회원 목록 (${s.requireData[0]['rows'].length})"),
                            children: [table(s.requireData[0])]),
                        const SizedBox(height: 18),
                        DropdownButtonFormField<int>(
                            isExpanded: true,
                            decoration:
                                const InputDecoration(labelText: '조회 보고서'),
                            initialValue: report,
                            items: [
                              for (int i = 0; i < titles.length; i++)
                                DropdownMenuItem(
                                    value: i + 1,
                                    child: Text('${i + 1}. ${titles[i]}'))
                            ],
                            onChanged: running
                                ? null
                                : (v) => setState(() {
                                      report = v!;
                                      value.text = params[report - 1].$2;
                                      result = null;
                                      error = null;
                                    })),
                        const SizedBox(height: 12),
                        TextField(
                            controller: value,
                            enabled: !running,
                            decoration: InputDecoration(
                                labelText: params[report - 1].$1),
                            onSubmitted: (_) => submit()),
                        const SizedBox(height: 12),
                        FilledButton(
                            onPressed: running ? null : submit,
                            child: Text(running ? '조회 중…' : '보고서 조회')),
                        if (error != null) Text(error!),
                        if (result != null)
                          Padding(
                              padding: const EdgeInsets.only(top: 14),
                              child: table(result!)),
                      ]);
                })),
      ]);
}
