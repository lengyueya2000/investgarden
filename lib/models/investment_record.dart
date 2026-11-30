class InvestmentRecord {
  final String id;
  final DateTime date;
  final double assets;
  final double profit;
  final String note;
  InvestmentRecord({required this.id, required this.date,
    required this.assets, required this.profit, required this.note});
  Map<String,dynamic> toJson() => {'id':id,'date':date.toIso8601String(),
    'assets':assets,'profit':profit,'note':note};
  factory InvestmentRecord.fromJson(Map<String,dynamic> j) => InvestmentRecord(
    id: j['id'] as String? ?? '',
    date: DateTime.tryParse(j['date'] as String? ?? '') ?? DateTime.fromMillisecondsSinceEpoch(0),
    assets: (j['assets'] as num?)?.toDouble() ?? 0,
    profit: (j['profit'] as num?)?.toDouble() ?? 0,
    note: j['note'] as String? ?? '',
  );
}
