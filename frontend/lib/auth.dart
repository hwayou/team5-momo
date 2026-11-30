part of 'main.dart';

class AuthPage extends StatefulWidget {
  const AuthPage({required this.onLogin, super.key});
  final VoidCallback onLogin;
  @override
  State<AuthPage> createState() => _AuthPageState();
}

class _AuthPageState extends State<AuthPage> {
  final name = TextEditingController(),
      password = TextEditingController(),
      confirm = TextEditingController();
  int step = -1;
  bool busy = false;
  String? error;
  int? region;
  Map<int, String> places = {};
  bool get signingUp => step >= 0;
  @override
  void dispose() {
    name.dispose();
    password.dispose();
    confirm.dispose();
    super.dispose();
  }

  void move(int next) {
    setState(() {
      step = next;
      error = null;
    });
  }

  void startSignup() {
    name.clear();
    password.clear();
    confirm.clear();
    region = null;
    move(0);
  }

  Future<void> submit() async {
    if (busy) return;
    setState(() {
      busy = true;
      error = null;
    });
    try {
      if (!signingUp) {
        await login(name.text.trim(), password.text);
        widget.onLogin();
        return;
      }
      if (step == 0 &&
          !RegExp(r'^[a-z][a-z0-9_]{2,29}$').hasMatch(name.text.trim()))
        throw const FormatException('영문 소문자로 시작하는 3~30자의 영문 소문자·숫자·밑줄을 사용하세요.');
      if (step == 1) {
        if (password.text.length < 8 || password.text.length > 128)
          throw const FormatException('비밀번호는 8~128자로 입력하세요.');
        if (password.text != confirm.text)
          throw const FormatException('두 비밀번호가 일치하지 않습니다.');
        places = await regions();
      }
      if (step == 2 && region == null)
        throw const FormatException('거주하는 동네를 선택해 주세요.');
      if (step < 3) {
        move(step + 1);
        return;
      }
      await api('members', method: 'POST', body: {
        'login': name.text.trim(),
        'password': password.text,
        'regionId': region
      });
      move(-1);
      await login(name.text.trim(), password.text);
      widget.onLogin();
    } catch (e) {
      if (mounted)
        setState(() {
          error = e is FormatException ? e.message : e.toString();
        });
    } finally {
      if (mounted)
        setState(() {
          busy = false;
        });
    }
  }

  Widget field(String label, TextEditingController controller,
          {bool secret = false}) =>
      Padding(
          padding: const EdgeInsets.only(bottom: 12),
          child: TextField(
            key: ValueKey(label),
            enabled: !busy,
            controller: controller,
            obscureText: secret,
            autocorrect: false,
            enableSuggestions: !secret,
            decoration: InputDecoration(labelText: label),
            onSubmitted: (_) => submit(),
          ));
  @override
  Widget build(BuildContext context) {
    const titles = ['아이디를 정해요', '비밀번호를 만들어요', '내 동네를 선택해요', '동네에 들어갈 준비가 됐어요'];
    const icons = [
      Icons.person_outline,
      Icons.lock_outline,
      Icons.radar_rounded,
      Icons.home_rounded
    ];
    return Center(
        child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 460),
            child: LayoutBuilder(
                builder: (context, bounds) => SingleChildScrollView(
                    padding: const EdgeInsets.fromLTRB(24, 18, 24, 28),
                    child: ConstrainedBox(
                        constraints: BoxConstraints(
                            minHeight: (bounds.maxHeight - 46)
                                .clamp(0.0, double.infinity)),
                        child: IntrinsicHeight(
                            child: Column(
                                crossAxisAlignment: CrossAxisAlignment.stretch,
                                children: [
                              Row(children: [
                                if (signingUp)
                                  IconButton(
                                      tooltip: '이전',
                                      onPressed: busy
                                          ? null
                                          : () {
                                              if (step == 0) {
                                                password.clear();
                                                confirm.clear();
                                              }
                                              move(step - 1);
                                            },
                                      icon:
                                          const Icon(Icons.arrow_back_rounded)),
                                const Text('momo',
                                    style: TextStyle(
                                        color: _protoAccentDeep,
                                        fontSize: 23,
                                        fontWeight: FontWeight.w900)),
                                const Spacer(),
                                if (signingUp) _StepDots(step: step, count: 4),
                              ]),
                              const Spacer(),
                              const SizedBox(height: 24),
                              Align(
                                  alignment: Alignment.centerLeft,
                                  child: Container(
                                      width: 72,
                                      height: 72,
                                      decoration: BoxDecoration(
                                          color: _protoAccentSoft,
                                          borderRadius:
                                              BorderRadius.circular(24)),
                                      child: Icon(
                                          signingUp
                                              ? icons[step]
                                              : Icons.pets_rounded,
                                          color: _protoAccent,
                                          size: 34))),
                              const SizedBox(height: 24),
                              Text(signingUp ? titles[step] : 'momo 로그인',
                                  style: const TextStyle(
                                      color: _protoText,
                                      fontSize: 31,
                                      fontWeight: FontWeight.w900,
                                      height: 1.12)),
                              const SizedBox(height: 26),
                              if (!signingUp || step == 0) field('아이디', name),
                              if (!signingUp || step == 1)
                                field('비밀번호', password, secret: true),
                              if (step == 1)
                                field('비밀번호 확인', confirm, secret: true),
                              if (step == 2)
                                DropdownButtonFormField<int>(
                                    initialValue: region,
                                    isExpanded: true,
                                    decoration: const InputDecoration(
                                        labelText: '거주 지역'),
                                    items: [
                                      for (final e in places.entries)
                                        DropdownMenuItem(
                                            value: e.key, child: Text(e.value))
                                    ],
                                    onChanged: (v) => setState(() {
                                          region = v;
                                        })),
                              if (step == 3)
                                Card(
                                    child: Column(children: [
                                  ListTile(
                                      title: const Text('아이디'),
                                      subtitle: Text(name.text.trim())),
                                  ListTile(
                                      title: const Text('내 동네'),
                                      subtitle: Text(places[region] ?? ''))
                                ])),
                              if (error != null)
                                Padding(
                                    padding:
                                        const EdgeInsets.symmetric(vertical: 8),
                                    child: Text(error!,
                                        style: TextStyle(
                                            color: Theme.of(context)
                                                .colorScheme
                                                .error))),
                              const Spacer(),
                              const SizedBox(height: 16),
                              FilledButton(
                                  onPressed: busy ? null : submit,
                                  child: Text(busy
                                      ? '처리 중…'
                                      : !signingUp
                                          ? '로그인'
                                          : step == 3
                                              ? '가입하고 시작하기'
                                              : '계속')),
                              if (!signingUp)
                                TextButton(
                                    onPressed: busy ? null : startSignup,
                                    child: const Text('회원가입')),
                            ])))))));
  }
}
