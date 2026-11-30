import 'package:flutter_test/flutter_test.dart';
import 'package:investgarden/models/investment_record.dart';
import 'package:investgarden/models/campaign.dart';
import 'package:investgarden/models/game_data.dart';
import 'package:investgarden/state/gamification.dart';

InvestmentRecord rec(DateTime d, double p) => InvestmentRecord(
  id:'x', date:d, assets:0, profit:p, note:'');
Campaign camp(String key, double target, {bool attacked=false}) => Campaign(
  weekKey:key, weekStart:startOfWeek(DateTime(2026,11,30)),
  targetAmount:target, attacked:attacked);

void main(){
  group('startOfWeek / isoWeekKey', (){
    test('周一返回自身', (){
      final d=DateTime(2026,11,30); // 2026-11-30 是周一
      expect(startOfWeek(d), DateTime(2026,11,30));
    });
    test('周日回到本周一', (){
      final d=DateTime(2026,12,6);
      expect(startOfWeek(d), DateTime(2026,11,30));
    });
    test('跨年周键', (){
      expect(isoWeekKey(DateTime(2026,12,31)), '2026-W53');
      expect(isoWeekKey(DateTime(2027,1,1)), '2026-W53');
    });
  });
  group('generateTarget', (){
    test('首次固定500', ()=> expect(generateTarget(0), 500));
    test('负数取500', ()=> expect(generateTarget(-100), 500));
    test('1.2倍', ()=> expect(generateTarget(1000), 1200));
    test('四舍五入到分', ()=> expect(generateTarget(333.33), 400));
  });
  group('weekProfitTotal', (){
    test('只算本周', (){
      final rs=[rec(DateTime(2026,11,30),100), rec(DateTime(2026,12,1),50),
        rec(DateTime(2026,12,7),20), rec(DateTime(2026,12,8),999)];
      expect(weekProfitTotal(rs,'2026-W49'), 150);
    });
  });
  group('canAttack', (){
    test('未进攻可打', ()=> expect(canAttack(camp('2026-W49',500)), true));
    test('已进攻不可打', ()=> expect(canAttack(camp('2026-W49',500,attacked:true)), false));
  });
  group('resolveAttack', (){
    final all={'500000','510000','710000'};
    test('兵力足够胜-占目标城', (){
      final r=resolveAttack(profitTotal:600,targetAmount:500,
        ownedCodes:{'500000'}, allCodes:all, targetCityCode:'510000', lostCityCode:'500000');
      expect(r.win,true); expect(r.newOwnedCodes,{'500000','510000'}); expect(r.result,'win');
    });
    test('兵力不足败-丢选中己方城', (){
      final r=resolveAttack(profitTotal:400,targetAmount:500,
        ownedCodes:{'500000','510000'}, allCodes:all, targetCityCode:'710000', lostCityCode:'510000');
      expect(r.win,false); expect(r.newOwnedCodes,{'500000'}); expect(r.result,'lose');
    });
    test('最后一座不丢', (){
      final r=resolveAttack(profitTotal:0,targetAmount:500,
        ownedCodes:{'500000'}, allCodes:all, targetCityCode:'510000', lostCityCode:'500000');
      expect(r.win,false); expect(r.newOwnedCodes,{'500000'});
    });
  });
  group('getOrCreateCampaign', (){
    test('getOrCreateCampaign 生成首周500', (){
      final g=GameData.initial();
      final c=getOrCreateCampaign(DateTime(2026,11,30), g);
      expect(c.targetAmount,500);
      expect(c.weekKey,'2026-W49');
    });
    test('getOrCreateCampaign 用上周1.2倍', (){
      final g=GameData(records:[rec(DateTime(2026,11,23),1000)],
        ownedCodes:{'500000'}, campaigns:[]);
      final c=getOrCreateCampaign(DateTime(2026,11,30), g);
      expect(c.targetAmount,1200);
    });
    test('手动覆盖优先', (){
      final g=GameData(records:[], ownedCodes:{'500000'}, campaigns:[], manualTargetOverride:800);
      expect(getOrCreateCampaign(DateTime(2026,11,30), g).targetAmount,800);
    });
  });
}
