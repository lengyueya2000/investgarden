class Campaign {
  final String weekKey;
  final DateTime weekStart;
  final double targetAmount;
  final bool attacked;
  final String? result;
  final String? targetCityCode;
  final String? lostCityCode;
  Campaign({required this.weekKey, required this.weekStart,
    required this.targetAmount, this.attacked=false, this.result,
    this.targetCityCode, this.lostCityCode});
  Campaign copyWith({double? targetAmount, bool? attacked, String? result,
      String? targetCityCode, String? lostCityCode}) => Campaign(
    weekKey: weekKey, weekStart: weekStart,
    targetAmount: targetAmount ?? this.targetAmount,
    attacked: attacked ?? this.attacked, result: result ?? this.result,
    targetCityCode: targetCityCode ?? this.targetCityCode,
    lostCityCode: lostCityCode ?? this.lostCityCode);
  Map<String,dynamic> toJson() => {'weekKey':weekKey,
    'weekStart':weekStart.toIso8601String(),'targetAmount':targetAmount,
    'attacked':attacked,'result':result,'targetCityCode':targetCityCode,
    'lostCityCode':lostCityCode};
  factory Campaign.fromJson(Map<String,dynamic> j) => Campaign(
    weekKey: j['weekKey'] as String? ?? '',
    weekStart: DateTime.tryParse(j['weekStart'] as String? ?? '') ?? DateTime.now(),
    targetAmount: (j['targetAmount'] as num?)?.toDouble() ?? 0,
    attacked: j['attacked'] as bool? ?? false,
    result: j['result'] as String?, targetCityCode: j['targetCityCode'] as String?,
    lostCityCode: j['lostCityCode'] as String?);
}
