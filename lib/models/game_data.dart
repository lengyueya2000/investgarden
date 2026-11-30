import 'investment_record.dart';
import 'campaign.dart';
class GameData {
  final List<InvestmentRecord> records;
  final Set<String> ownedCodes;
  final List<Campaign> campaigns;
  final double? manualTargetOverride;
  GameData({required this.records, required this.ownedCodes,
    required this.campaigns, this.manualTargetOverride});
  factory GameData.initial() => GameData(records: const [],
    ownedCodes: const {'500000'}, campaigns: const []);
  Map<String,dynamic> toJson() => {
    'records': records.map((r)=>r.toJson()).toList(),
    'ownedCodes': ownedCodes.toList()..sort(),
    'campaigns': campaigns.map((c)=>c.toJson()).toList(),
    'manualTargetOverride': manualTargetOverride};
  factory GameData.fromJson(Map<String,dynamic> j) => GameData(
    records: (j['records'] as List?)?.map((e)=>InvestmentRecord.fromJson(e as Map<String,dynamic>)).toList() ?? [],
    ownedCodes: (j['ownedCodes'] as List?)?.map((e)=>e as String).toSet() ?? {'500000'},
    campaigns: (j['campaigns'] as List?)?.map((e)=>Campaign.fromJson(e as Map<String,dynamic>)).toList() ?? [],
    manualTargetOverride: (j['manualTargetOverride'] as num?)?.toDouble());
}
