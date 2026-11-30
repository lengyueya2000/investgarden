import '../models/investment_record.dart';
import '../models/campaign.dart';
import '../models/game_data.dart';

DateTime startOfWeek(DateTime d) {
  final date = DateTime(d.year, d.month, d.day);
  return date.subtract(Duration(days: date.weekday - 1));
}

String isoWeekKey(DateTime d) {
  // ISO 周：以周四所在年份为准。
  // 第 1 周 = 含该 ISO 年第一个周四的那一周（等价于含 1 月 4 日的那一周）。
  // 注意：不能直接用 1 月 4 日作锚点并 floor——当 1 月 4 日为周日时（如 2026
  // 年）会整体偏移一周。先求该年第一个周四，再用 round 计算周数。
  final thu = startOfWeek(d).add(const Duration(days: 3));
  final jan4 = DateTime(thu.year, 1, 4);
  final firstMonday = jan4.subtract(Duration(days: jan4.weekday - 1));
  final firstThursday = firstMonday.add(const Duration(days: 3));
  final week = ((thu.difference(firstThursday).inDays) / 7).round() + 1;
  return '${thu.year}-W${week.toString().padLeft(2, '0')}';
}

double generateTarget(double lastWeekTotal) =>
    lastWeekTotal <= 0 ? 500 : (lastWeekTotal * 1.2).roundToDouble();

double weekProfitTotal(List<InvestmentRecord> records, String weekKey) => records
    .where((r) => isoWeekKey(r.date) == weekKey)
    .fold(0.0, (sum, r) => sum + r.profit);

bool canAttack(Campaign c) => !c.attacked;

class AttackOutcome {
  final bool win;
  final Set<String> newOwnedCodes;
  final String result;
  AttackOutcome({required this.win, required this.newOwnedCodes, required this.result});
}

AttackOutcome resolveAttack({
  required double profitTotal, required double targetAmount,
  required Set<String> ownedCodes, required Set<String> allCodes,
  required String targetCityCode, required String lostCityCode,
}) {
  final win = profitTotal >= targetAmount;
  final next = Set<String>.from(ownedCodes);
  if (win) {
    if (allCodes.contains(targetCityCode)) next.add(targetCityCode);
  } else if (ownedCodes.length > 1 && ownedCodes.contains(lostCityCode)) {
    next.remove(lostCityCode); // 强制保留最后 1 座由 length>1 保证
  }
  return AttackOutcome(win: win, newOwnedCodes: next, result: win ? 'win' : 'lose');
}

Campaign getOrCreateCampaign(DateTime now, GameData data) {
  final key = isoWeekKey(now);
  final existing = data.campaigns.where((c) => c.weekKey == key);
  if (existing.isNotEmpty) return existing.first;
  final lastWeekKey = isoWeekKey(startOfWeek(now).subtract(const Duration(days: 1)));
  final lastTotal = weekProfitTotal(data.records, lastWeekKey);
  return Campaign(
    weekKey: key, weekStart: startOfWeek(now),
    targetAmount: data.manualTargetOverride ?? generateTarget(lastTotal));
}
