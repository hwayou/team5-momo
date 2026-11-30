// Adapted from momo's Flutter home_page.dart and home_widgets.dart (31cffac^).
part of 'main.dart';

const _protoBg = Color(0xFFF5EFE6);
const _protoBgTint = Color(0xFFFBF7F0);
const _protoText = Color(0xFF2C261F);
const _protoTextMute = Color(0xFF8B7F70);
const _protoTextFaint = Color(0xFFB6AB9A);
const _protoLine = Color(0xFFEDE4D6);
const _protoAccent = Color(0xFFE8744D);
const _protoAccentSoft = Color(0x1CE8744D);

class _SimpleTopHeader extends StatelessWidget {
  const _SimpleTopHeader({
    required this.title,
    required this.subtitle,
    required this.icon,
  });

  final String title;
  final String subtitle;
  final IconData icon;

  @override
  Widget build(BuildContext context) {
    return DecoratedBox(
      decoration: const BoxDecoration(
        color: _protoBgTint,
        border: Border(bottom: BorderSide(color: _protoLine)),
      ),
      child: SafeArea(
        bottom: false,
        child: Padding(
          padding: const EdgeInsets.fromLTRB(18, 16, 18, 14),
          child: Row(
            children: [
              Container(
                width: 44,
                height: 44,
                decoration: BoxDecoration(
                  color: _protoAccentSoft,
                  borderRadius: BorderRadius.circular(15),
                ),
                child: Icon(icon, color: _protoAccent),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      title,
                      style: const TextStyle(
                        color: _protoText,
                        fontSize: 24,
                        fontWeight: FontWeight.w900,
                      ),
                    ),
                    const SizedBox(height: 2),
                    Text(
                      subtitle,
                      style: const TextStyle(
                        color: _protoTextMute,
                        fontSize: 12.5,
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                  ],
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _FeedPostTile extends StatelessWidget {
  const _FeedPostTile(
      {required this.post, required this.regionLabel, required this.onTap});
  final FeedPost post;
  final String regionLabel;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return InkWell(
      onTap: onTap,
      child: Padding(
        padding: const EdgeInsets.fromLTRB(18, 15, 18, 15),
        child: Row(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            _AnimalAvatar(index: post.authorId, size: 44),
            const SizedBox(width: 12),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    crossAxisAlignment: CrossAxisAlignment.baseline,
                    textBaseline: TextBaseline.alphabetic,
                    children: [
                      Flexible(
                        child: Text(
                          '회원 ${post.authorId}',
                          maxLines: 1,
                          overflow: TextOverflow.ellipsis,
                          style: const TextStyle(
                            color: _protoText,
                            fontSize: 14.5,
                            fontWeight: FontWeight.w900,
                          ),
                        ),
                      ),
                      const SizedBox(width: 6),
                      Flexible(
                        child: Text(
                          regionLabel,
                          maxLines: 1,
                          overflow: TextOverflow.ellipsis,
                          style: const TextStyle(
                            color: _protoTextMute,
                            fontSize: 12,
                            fontWeight: FontWeight.w600,
                          ),
                        ),
                      ),
                      const SizedBox(width: 6),
                      Text(
                        post.createdTime.substring(0, 10),
                        style: const TextStyle(
                          color: _protoTextFaint,
                          fontSize: 12,
                          fontWeight: FontWeight.w600,
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 4),
                  Text(
                    post.title,
                    style: const TextStyle(
                      color: _protoText,
                      fontSize: 14.5,
                      height: 1.55,
                      fontWeight: FontWeight.w700,
                    ),
                  ),
                  const SizedBox(height: 3),
                  Text(
                    post.body.replaceAll(RegExp(r'[\r\n]+'), ' '),
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                    style: const TextStyle(color: _protoText, fontSize: 14),
                  ),
                  if (post.photoUrl != null) _PostPhoto(url: post.photoUrl!),
                  const SizedBox(height: 6),
                  Row(children: [
                    const Icon(Icons.favorite_border,
                        size: 15, color: _protoTextMute),
                    const SizedBox(width: 5),
                    Text('공감 ${post.likeCount}개',
                        style: const TextStyle(
                            color: _protoTextMute, fontSize: 12)),
                    const SizedBox(width: 12),
                    const Icon(Icons.chat_bubble_outline_rounded,
                        size: 15, color: _protoTextMute),
                    const SizedBox(width: 5),
                    Text('댓글 ${post.commentCount}개',
                        style: const TextStyle(
                            color: _protoTextMute, fontSize: 12)),
                  ]),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _AnimalAvatar extends StatelessWidget {
  const _AnimalAvatar({
    required this.index,
    required this.size,
  });

  final int index;
  final double size;

  @override
  Widget build(BuildContext context) {
    final palette = _avatarPalettes[index % _avatarPalettes.length];
    return Container(
      width: size,
      height: size,
      decoration: BoxDecoration(
        shape: BoxShape.circle,
        gradient: LinearGradient(
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
          colors: [palette.background, palette.backgroundAlt],
        ),
      ),
      child: Icon(palette.icon, color: palette.foreground, size: size * 0.56),
    );
  }
}

class _AvatarPalette {
  const _AvatarPalette({
    required this.background,
    required this.backgroundAlt,
    required this.foreground,
    required this.icon,
  });

  final Color background;
  final Color backgroundAlt;
  final Color foreground;
  final IconData icon;
}

const _avatarPalettes = [
  _AvatarPalette(
    background: Color(0xFFFFD7DE),
    backgroundAlt: Color(0xFFFFC2CD),
    foreground: Color(0xFFD14E66),
    icon: Icons.cruelty_free_rounded,
  ),
  _AvatarPalette(
    background: Color(0xFFFFE2C0),
    backgroundAlt: Color(0xFFFFCE9A),
    foreground: Color(0xFFDC842F),
    icon: Icons.pets_rounded,
  ),
  _AvatarPalette(
    background: Color(0xFFEFE2CF),
    backgroundAlt: Color(0xFFE0CDB0),
    foreground: Color(0xFFA98A5C),
    icon: Icons.pets_rounded,
  ),
  _AvatarPalette(
    background: Color(0xFFCCDFF6),
    backgroundAlt: Color(0xFFAFCBEF),
    foreground: Color(0xFF3F69A6),
    icon: Icons.flutter_dash,
  ),
  _AvatarPalette(
    background: Color(0xFFF6E4AC),
    backgroundAlt: Color(0xFFEDD37F),
    foreground: Color(0xFFB58F22),
    icon: Icons.nightlight_round,
  ),
  _AvatarPalette(
    background: Color(0xFFFDE7B4),
    backgroundAlt: Color(0xFFF7D684),
    foreground: Color(0xFFCF9C2E),
    icon: Icons.circle,
  ),
  _AvatarPalette(
    background: Color(0xFFFFD0BB),
    backgroundAlt: Color(0xFFFFB69A),
    foreground: Color(0xFFE0552C),
    icon: Icons.pets_rounded,
  ),
  _AvatarPalette(
    background: Color(0xFFE9CDA6),
    backgroundAlt: Color(0xFFD9B488),
    foreground: Color(0xFF94632F),
    icon: Icons.face_rounded,
  ),
  _AvatarPalette(
    background: Color(0xFFE5D6BA),
    backgroundAlt: Color(0xFFD4C09A),
    foreground: Color(0xFF917A4C),
    icon: Icons.forest_rounded,
  ),
];

const _protoAccentDeep = Color(0xFFC8552F);
const _protoFillStrong = Color(0xFFE6DBC9);

enum _PrototypeTab { feed, me, admin }

class _PrototypeTabBar extends StatelessWidget {
  const _PrototypeTabBar({
    required this.activeTab,
    required this.onSelect,
    required this.isAdmin,
  });

  final bool isAdmin;
  final _PrototypeTab activeTab;
  final ValueChanged<_PrototypeTab> onSelect;

  @override
  Widget build(BuildContext context) {
    final bottom = MediaQuery.of(context).padding.bottom;
    return Positioned(
      left: 0,
      right: 0,
      bottom: 0,
      child: ClipRect(
        child: ColoredBox(
          color: const Color(0xEBFBF7F0),
          child: Container(
            padding: EdgeInsets.fromLTRB(10, 9, 10, 7 + bottom),
            decoration: const BoxDecoration(
              border: Border(top: BorderSide(color: _protoLine)),
            ),
            child: Row(
              mainAxisAlignment: MainAxisAlignment.spaceAround,
              children: [
                Expanded(
                  child: _TabButton(
                    tab: _PrototypeTab.feed,
                    activeTab: activeTab,
                    icon: Icons.home_rounded,
                    label: "피드",
                    tooltip: "피드",
                    onSelect: onSelect,
                  ),
                ),
                if (isAdmin)
                  Expanded(
                      child: _TabButton(
                          tab: _PrototypeTab.admin,
                          activeTab: activeTab,
                          icon: Icons.assessment_outlined,
                          label: "관리",
                          tooltip: "관리자 페이지",
                          onSelect: onSelect)),
                Expanded(
                  child: _TabButton(
                    tab: _PrototypeTab.me,
                    activeTab: activeTab,
                    icon: Icons.person_rounded,
                    label: "내정보",
                    tooltip: "내정보",
                    onSelect: onSelect,
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}

class _TabButton extends StatelessWidget {
  const _TabButton({
    required this.tab,
    required this.activeTab,
    required this.icon,
    required this.label,
    required this.tooltip,
    required this.onSelect,
  });

  final _PrototypeTab tab;
  final _PrototypeTab activeTab;
  final IconData icon;
  final String label;
  final String tooltip;
  final ValueChanged<_PrototypeTab> onSelect;

  @override
  Widget build(BuildContext context) {
    final selected = tab == activeTab;
    final color = selected ? _protoAccent : _protoTextFaint;
    return Tooltip(
      message: tooltip,
      child: InkWell(
        onTap: () => onSelect(tab),
        borderRadius: BorderRadius.circular(18),
        child: SizedBox(
          width: double.infinity,
          height: 50,
          child: Column(
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              Icon(icon, color: color, size: 25),
              const SizedBox(height: 3),
              Text(
                label,
                style: TextStyle(
                  color: color,
                  fontSize: 10.5,
                  fontWeight: selected ? FontWeight.w900 : FontWeight.w700,
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _ComposerFab extends StatelessWidget {
  const _ComposerFab({required this.onPressed});

  final VoidCallback onPressed;

  @override
  Widget build(BuildContext context) {
    final bottom = MediaQuery.of(context).padding.bottom;
    return Positioned(
      right: 18,
      bottom: 88 + bottom,
      child: SizedBox(
        width: 56,
        height: 56,
        child: DecoratedBox(
          decoration: BoxDecoration(
            gradient: const LinearGradient(
              begin: Alignment.topLeft,
              end: Alignment.bottomRight,
              colors: [_protoAccent, _protoAccentDeep],
            ),
            borderRadius: BorderRadius.circular(20),
            boxShadow: const [
              BoxShadow(
                color: Color(0x66E8744D),
                blurRadius: 26,
                offset: Offset(0, 10),
              ),
            ],
          ),
          child: IconButton(
            tooltip: "글쓰기",
            onPressed: onPressed,
            icon: const Icon(Icons.add_rounded, color: Colors.white, size: 28),
          ),
        ),
      ),
    );
  }
}

class _StepDots extends StatelessWidget {
  const _StepDots({required this.step, required this.count});

  final int step;
  final int count;

  @override
  Widget build(BuildContext context) {
    return Row(
      children: List.generate(count, (index) {
        final active = index == step;
        return AnimatedContainer(
          duration: const Duration(milliseconds: 180),
          width: active ? 22 : 7,
          height: 7,
          margin: const EdgeInsets.only(left: 5),
          decoration: BoxDecoration(
            color: active ? _protoAccent : _protoFillStrong,
            borderRadius: BorderRadius.circular(999),
          ),
        );
      }),
    );
  }
}

const _protoSurface = Colors.white;
const _protoShadow = [
  BoxShadow(color: Color(0x14704620), blurRadius: 18, offset: Offset(0, 6))
];

class _FeedHeader extends StatelessWidget {
  const _FeedHeader({
    required this.locationLabel,
    required this.onSearch,
    required this.onRefresh,
  });

  final String locationLabel;
  final VoidCallback onSearch;
  final VoidCallback onRefresh;

  @override
  Widget build(BuildContext context) {
    return DecoratedBox(
      decoration: const BoxDecoration(
        color: _protoBgTint,
        border: Border(bottom: BorderSide(color: _protoLine)),
      ),
      child: SafeArea(
        bottom: false,
        child: Padding(
          padding: const EdgeInsets.fromLTRB(18, 8, 18, 12),
          child: Column(
            children: [
              Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        const Text(
                          "지금 내 동네",
                          style: TextStyle(
                            color: _protoTextMute,
                            fontSize: 11.5,
                            fontWeight: FontWeight.w700,
                          ),
                        ),
                        const SizedBox(height: 2),
                        Row(
                          children: [
                            Flexible(
                              child: Text(
                                locationLabel,
                                maxLines: 1,
                                overflow: TextOverflow.ellipsis,
                                style: const TextStyle(
                                  color: _protoText,
                                  fontSize: 25,
                                  fontWeight: FontWeight.w900,
                                  height: 1.05,
                                ),
                              ),
                            ),
                          ],
                        ),
                      ],
                    ),
                  ),
                  const SizedBox(width: 12),
                  _HeaderIconButton(
                    icon: Icons.search_rounded,
                    tooltip: "동네 글 검색",
                    onPressed: onSearch,
                  ),
                  const SizedBox(width: 8),
                  _HeaderIconButton(
                    icon: Icons.refresh_rounded,
                    tooltip: "새로고침",
                    onPressed: onRefresh,
                  ),
                ],
              ),
              const SizedBox(height: 12),
              Row(
                children: [
                  Container(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 12,
                      vertical: 7,
                    ),
                    decoration: BoxDecoration(
                      color: _protoAccentSoft,
                      borderRadius: BorderRadius.circular(999),
                    ),
                    child: const Row(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        Icon(Icons.radar_rounded,
                            color: _protoAccent, size: 15),
                        SizedBox(width: 6),
                        Text(
                          "내 지역과 이웃 지역",
                          style: TextStyle(
                            color: _protoAccent,
                            fontSize: 12.5,
                            fontWeight: FontWeight.w900,
                          ),
                        ),
                      ],
                    ),
                  ),
                ],
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _HeaderIconButton extends StatelessWidget {
  const _HeaderIconButton({
    required this.icon,
    required this.tooltip,
    required this.onPressed,
  });

  final IconData icon;
  final String tooltip;
  final VoidCallback onPressed;

  @override
  Widget build(BuildContext context) {
    return SizedBox(
      width: 40,
      height: 40,
      child: DecoratedBox(
        decoration: BoxDecoration(
          color: _protoSurface,
          borderRadius: BorderRadius.circular(13),
          border: Border.all(color: _protoLine),
          boxShadow: _protoShadow,
        ),
        child: IconButton(
            tooltip: tooltip,
            onPressed: onPressed,
            icon: Icon(icon, color: _protoText, size: 20)),
      ),
    );
  }
}

class _PostPhoto extends StatelessWidget {
  const _PostPhoto({required this.url});
  final String url;

  @override
  Widget build(BuildContext context) {
    final uri = Uri.base.resolve(url);
    if (!['http', 'https'].contains(uri.scheme)) return const SizedBox.shrink();
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 10),
      child: ClipRRect(
        borderRadius: BorderRadius.circular(16),
        child: AspectRatio(
          aspectRatio: 16 / 9,
          child: Image.network(
            uri.toString(),
            fit: BoxFit.cover,
            semanticLabel: '게시글 사진',
            webHtmlElementStrategy: WebHtmlElementStrategy.fallback,
            errorBuilder: (_, __, ___) =>
                const Center(child: Text('사진을 불러올 수 없습니다.')),
          ),
        ),
      ),
    );
  }
}
