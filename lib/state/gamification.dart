import '../models/profile.dart';
import '../models/record.dart';

/// 纯计算逻辑（便于单测）：连击、经验升级、勋章判定

int computeStreak(DateTime? last, DateTime now) {
  if (last == null) return 1;
  final l = DateTime(last.year, last.month, last.day);
  final n = DateTime(now.year, now.month, now.day);
  final diff = n.difference(l).inDays;
  if (diff <= 0) return 1; // 同一天或未来（异常）视为 1
  if (diff == 1) return 1; // 由调用方在旧 streak 基础上 +1，这里返回步进
  return 0; // 断签
}

/// 返回记录后的新档案（经验 +10、金币 +5、连击更新、升级、勋章）
Profile applyRecord(Profile p, InvestmentRecord record, {DateTime? now}) {
  final today = now ?? DateTime.now();
  final day = DateTime(today.year, today.month, today.day);

  // ---- 连击 ----
  int newStreak = 1;
  if (p.lastRecordDate != null) {
    final last = DateTime(
      p.lastRecordDate!.year,
      p.lastRecordDate!.month,
      p.lastRecordDate!.day,
    );
    final diff = day.difference(last).inDays;
    if (diff == 0) {
      newStreak = p.streak == 0 ? 1 : p.streak; // 同一天重复记录不加连击
    } else if (diff == 1) {
      newStreak = p.streak + 1;
    } else {
      newStreak = 1; // 断签重置
    }
  }
  final newBest = p.bestStreak > newStreak ? p.bestStreak : newStreak;

  // ---- 经验 / 等级 ----
  final gainedExp = p.exp + kExpPerRecord;
  int level = p.level;
  int exp = gainedExp;
  while (exp >= level * 100) {
    exp -= level * 100;
    level += 1;
  }

  // ---- 勋章 ----
  final badges = Set<String>.from(p.badges);
  badges.add('first');
  if (newStreak >= 7) badges.add('streak7');
  if (record.profit > 0) badges.add('profit');

  return p.copyWith(
    level: level,
    exp: exp,
    coins: p.coins + kCoinsPerRecord,
    streak: newStreak,
    bestStreak: newBest,
    lastRecordDate: day,
    badges: badges,
  );
}

const int kExpPerRecord = 10;
const int kCoinsPerRecord = 5;

/// 30 天勋章需在“累计记录天数”维度判定
Set<String> applyDayCountBadges(Set<String> badges, int uniqueDays) {
  final result = Set<String>.from(badges);
  if (uniqueDays >= 30) result.add('days30');
  return result;
}

/// 今天的全部记录（一天可多次投喂）
List<InvestmentRecord> recordsToday(List<InvestmentRecord> records,
    {DateTime? now}) {
  final today = now ?? DateTime.now();
  return records.where((r) {
    final d = r.date;
    return d.year == today.year && d.month == today.month && d.day == today.day;
  }).toList();
}

/// 今日是否已记录
bool hasRecordedToday(List<InvestmentRecord> records, {DateTime? now}) =>
    recordsToday(records, now: now).isNotEmpty;

/// 累计收益
double totalProfit(List<InvestmentRecord> records) =>
    records.fold(0.0, (sum, r) => sum + r.profit);
