import 'dart:ui' show Offset;
import 'package:flutter_test/flutter_test.dart';
import 'package:investgarden/models/investment_record.dart';
import 'package:investgarden/models/campaign.dart';
import 'package:investgarden/models/game_data.dart';

void main(){
  test('InvestmentRecord JSON round-trip', (){
    final r = InvestmentRecord(id:'a', date:DateTime(2026,11,30,10,30),
      assets:1234.56, profit:78.9, note:'测试');
    final back = InvestmentRecord.fromJson(r.toJson());
    expect(back.id,'a'); expect(back.profit,78.9); expect(back.note,'测试');
    expect(back.date, DateTime(2026,11,30,10,30));
  });
  test('Campaign JSON round-trip', (){
    final c = Campaign(weekKey:'2026-W49', weekStart:DateTime(2026,11,30),
      targetAmount:600, attacked:true, result:'win', targetCityCode:'510000');
    final back = Campaign.fromJson(c.toJson());
    expect(back.weekKey,'2026-W49'); expect(back.result,'win');
    expect(back.targetCityCode,'510000');
  });
  test('GameData JSON round-trip keeps owned codes', (){
    final g = GameData(records:[], ownedCodes:{'500000','510000'},
      campaigns:[], manualTargetOverride:800);
    final back = GameData.fromJson(g.toJson());
    expect(back.ownedCodes, {'500000','510000'});
    expect(back.manualTargetOverride, 800);
  });
}
