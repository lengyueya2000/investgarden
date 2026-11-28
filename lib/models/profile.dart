/// 用户养成档案：等级 / 经验 / 金币 / 连击 / 勋章
class Profile {
  final int level;
  final int exp;
  final int coins;
  final int streak;
  final int bestStreak;
  final DateTime? lastRecordDate;
  final Set<String> badges;
  final bool soundOn;
  final bool darkMode;

  Profile({
    this.level = 1,
    this.exp = 0,
    this.coins = 0,
    this.streak = 0,
    this.bestStreak = 0,
    this.lastRecordDate,
    Set<String>? badges,
    this.soundOn = false,
    this.darkMode = false,
  }) : badges = badges ?? <String>{};

  /// 升到下一级所需经验
  int get expToNext => level * 100;

  /// 当前等级内已获得的经验进度 0.0 ~ 1.0
  double get levelProgress =>
      expToNext == 0 ? 0 : (exp % expToNext) / expToNext;

  bool hasBadge(String id) => badges.contains(id);

  Profile copyWith({
    int? level,
    int? exp,
    int? coins,
    int? streak,
    int? bestStreak,
    DateTime? lastRecordDate,
    Set<String>? badges,
    bool? soundOn,
    bool? darkMode,
  }) =>
      Profile(
        level: level ?? this.level,
        exp: exp ?? this.exp,
        coins: coins ?? this.coins,
        streak: streak ?? this.streak,
        bestStreak: bestStreak ?? this.bestStreak,
        lastRecordDate: lastRecordDate ?? this.lastRecordDate,
        badges: badges ?? this.badges,
        soundOn: soundOn ?? this.soundOn,
        darkMode: darkMode ?? this.darkMode,
      );

  Map<String, dynamic> toJson() => {
        'level': level,
        'exp': exp,
        'coins': coins,
        'streak': streak,
        'bestStreak': bestStreak,
        'lastRecordDate': lastRecordDate?.toIso8601String(),
        'badges': badges.toList(),
        'soundOn': soundOn,
        'darkMode': darkMode,
      };

  factory Profile.fromJson(Map<String, dynamic> json) => Profile(
        level: json['level'] as int? ?? 1,
        exp: json['exp'] as int? ?? 0,
        coins: json['coins'] as int? ?? 0,
        streak: json['streak'] as int? ?? 0,
        bestStreak: json['bestStreak'] as int? ?? 0,
        lastRecordDate: json['lastRecordDate'] == null
            ? null
            : DateTime.parse(json['lastRecordDate'] as String),
        badges: ((json['badges'] as List<dynamic>?) ?? <dynamic>[])
            .map((e) => e.toString())
            .toSet(),
        soundOn: json['soundOn'] as bool? ?? false,
        darkMode: json['darkMode'] as bool? ?? false,
      );
}

/// 勋章定义
class BadgeDef {
  final String id;
  final String name;
  final String description;
  final String icon; // Material icon 名称对应 IconData 在 UI 层映射

  const BadgeDef({
    required this.id,
    required this.name,
    required this.description,
    required this.icon,
  });
}

const List<BadgeDef> kBadges = [
  BadgeDef(
    id: 'first',
    name: '初次相遇',
    description: '完成第一笔记录',
    icon: 'paw',
  ),
  BadgeDef(
    id: 'streak7',
    name: '七日之约',
    description: '连续记录 7 天',
    icon: 'local_fire_department',
  ),
  BadgeDef(
    id: 'profit',
    name: '小小丰收',
    description: '累计收益为正',
    icon: 'trending_up',
  ),
  BadgeDef(
    id: 'days30',
    name: '月度伙伴',
    description: '累计记录 30 天',
    icon: 'calendar_month',
  ),
];
