import 'dart:async';
import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:flutter/gestures.dart';
import 'package:http/http.dart' as http;
import 'package:web/web.dart' as web;
part 'feed_widgets.dart';
part 'auth.dart';
part 'home.dart';
part 'detail.dart';
part 'admin.dart';

typedef RowData = Map<String, dynamic>;

class ApiError implements Exception {
  ApiError(this.status, this.message);
  final int status;
  final String message;
  @override
  String toString() => message;
}

Future<dynamic> api(String path,
    {String method = 'GET', Object? body, bool form = false}) async {
  final req = http.Request(method, Uri.base.resolve('../$path'));
  if (body != null) {
    if (form) {
      req.bodyFields = Map<String, String>.from(body as Map);
    } else {
      req.headers['Content-Type'] = 'application/json';
      req.body = jsonEncode(body);
    }
  }
  req.headers['Accept'] = 'application/json';
  final response = await http.Response.fromStream(await req.send());
  if (response.statusCode >= 400) {
    final messages = {
      400: '입력한 값을 확인해 주세요.',
      401: '로그인이 필요합니다.',
      403: '이 작업을 할 권한이 없습니다.',
      404: '대상을 찾을 수 없습니다.',
      409: '이미 사용 중인 값입니다.'
    };
    if (response.statusCode == 401 && path != 'login' && path != 'me/activity')
      web.window.location.replace(Uri.base.resolve('../login').toString());
    throw ApiError(response.statusCode,
        messages[response.statusCode] ?? '요청을 처리하지 못했습니다.');
  }
  return response.bodyBytes.isEmpty
      ? null
      : jsonDecode(utf8.decode(response.bodyBytes));
}

List<RowData> rows(dynamic table) => [
      for (final row in table['rows'])
        Map.fromIterables(
            List<String>.from(table['columns']), List<dynamic>.from(row))
    ];
Future<Map<int, String>> regions() async => {
      for (final row in rows(await api('regions')))
        int.parse(row['REGION_ID']):
            '${row['PROVINCE_NAME']} ${row['REGION_NAME']}'
    };
Future<void> login(String name, String password) async {
  try {
    await api('login',
        method: 'POST',
        form: true,
        body: {'login': name, 'password': password, 'web': 'true'});
  } on ApiError catch (e) {
    if (e.status == 401) throw ApiError(401, '아이디 또는 비밀번호를 확인해 주세요.');
    rethrow;
  }
}

class FeedPost {
  FeedPost.fromJson(RowData row)
      : id = row['postId'],
        title = row['title'],
        body = row['body'],
        commentCount = row['commentCount'],
        likeCount = row['likeCount'],
        authorId = row['authorId'],
        regionId = row['regionId'],
        createdTime = row['createdTime'],
        photoUrl = row['photoUrl'],
        cursor = row['cursor'];
  final String? photoUrl;
  final int id, authorId, regionId, commentCount, likeCount;
  final String title, body, createdTime, cursor;
}

void notice(BuildContext c, String s) {
  ScaffoldMessenger.of(c)
    ..hideCurrentSnackBar()
    ..showSnackBar(SnackBar(content: Text(s)));
}

void main() => runApp(MaterialApp(
    debugShowCheckedModeBanner: false,
    title: 'momo',
    theme: ThemeData(
      fontFamily: 'Pretendard',
      scaffoldBackgroundColor: _protoBg,
      colorScheme: ColorScheme.fromSeed(
          seedColor: _protoAccent,
          primary: _protoAccentDeep,
          surface: _protoBgTint),
      inputDecorationTheme: InputDecorationTheme(
          filled: true,
          fillColor: Colors.white,
          border: OutlineInputBorder(borderRadius: BorderRadius.circular(16))),
      filledButtonTheme: FilledButtonThemeData(
          style: FilledButton.styleFrom(
              backgroundColor: _protoText,
              foregroundColor: Colors.white,
              minimumSize: const Size(64, 48))),
    ),
    home: const SessionPage()));

class SessionPage extends StatefulWidget {
  const SessionPage({super.key});
  @override
  State<SessionPage> createState() => _SessionPageState();
}

class _SessionPageState extends State<SessionPage> {
  late Future<RowData?> session = loadSession();
  Future<RowData?> loadSession() async {
    try {
      return await api('me/activity');
    } on ApiError catch (e) {
      if (e.status == 401) return null;
      rethrow;
    }
  }

  void reload() => setState(() {
        session = loadSession();
      });
  @override
  Widget build(BuildContext c) => Scaffold(
      body: SafeArea(
          child: Center(
              child: ConstrainedBox(
                  constraints: const BoxConstraints(maxWidth: 720),
                  child: FutureBuilder<RowData?>(
                      future: session,
                      builder: (c, s) {
                        if (s.connectionState != ConnectionState.done)
                          return const Center(
                              child: CircularProgressIndicator());
                        if (s.hasError)
                          return Center(
                              child: TextButton(
                                  onPressed: reload,
                                  child: const Text('연결을 확인하고 다시 시도')));
                        if (s.data == null) return AuthPage(onLogin: reload);
                        return HomePage(initial: s.requireData!, onEnd: reload);
                      })))));
}
