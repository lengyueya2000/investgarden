import 'package:uuid/uuid.dart';

/// 一笔每日投资记录（单位：人民币 ¥）
class InvestmentRecord {
  final String id;
  final DateTime date;
  final double assets;
  final double profit;
  final String note;

  InvestmentRecord({
    String? id,
    DateTime? date,
    required this.assets,
    required this.profit,
    this.note = '',
  })  : id = id ?? const Uuid().v4(),
        date = date ?? DateTime.now();

  DateTime get day => DateTime(date.year, date.month, date.day);

  bool get profitable => profit > 0;

  Map<String, dynamic> toJson() => {
        'id': id,
        'date': date.toIso8601String(),
        'assets': assets,
        'profit': profit,
        'note': note,
      };

  factory InvestmentRecord.fromJson(Map<String, dynamic> json) =>
      InvestmentRecord(
        id: json['id'] as String?,
        date: DateTime.parse(json['date'] as String),
        assets: (json['assets'] as num).toDouble(),
        profit: (json['profit'] as num).toDouble(),
        note: json['note'] as String? ?? '',
      );

  InvestmentRecord copyWith({
    String? id,
    DateTime? date,
    double? assets,
    double? profit,
    String? note,
  }) =>
      InvestmentRecord(
        id: id ?? this.id,
        date: date ?? this.date,
        assets: assets ?? this.assets,
        profit: profit ?? this.profit,
        note: note ?? this.note,
      );
}
