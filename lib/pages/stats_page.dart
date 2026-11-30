import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../state/game_state.dart';
class StatsPage extends StatelessWidget{
  const StatsPage({super.key});
  @override Widget build(BuildContext context){
    final gs=context.watch<GameState>();
    final total=gs.data.records.fold(0.0,(s,r)=>s+r.profit);
    final wins=gs.data.campaigns.where((c)=>c.result=='win').length;
    final attacks=gs.data.campaigns.where((c)=>c.attacked).length;
    return SingleChildScrollView(padding:const EdgeInsets.all(16),child:Column(children:[
      Text('累计收益 ¥${total.toStringAsFixed(2)}',style:Theme.of(context).textTheme.titleLarge),
      const SizedBox(height:12),
      Card(child:ListTile(title:const Text('攻城战绩'),
        subtitle:Text('占领 ${gs.ownedCodes.length} / 35 · 进攻 $attacks 次 · 胜 $wins 次'))),
    ]));
  }
}
