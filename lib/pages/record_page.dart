import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../state/game_state.dart';
class RecordPage extends StatefulWidget{
  const RecordPage({super.key});
  @override State<RecordPage> createState()=>_RecordPageState();
}
class _RecordPageState extends State<RecordPage>{
  final _profit=TextEditingController(), _assets=TextEditingController(), _note=TextEditingController();
  String? _error;
  @override Widget build(BuildContext context){
    final gs=context.watch<GameState>();
    return SingleChildScrollView(padding:const EdgeInsets.all(16),child:Column(children:[
      Text('本周累计兵力 ¥${gs.weekProfit.toStringAsFixed(2)}',
        style:Theme.of(context).textTheme.titleMedium),
      TextField(controller:_profit,keyboardType:const TextInputType.numberWithOptions(decimal:true, signed:true),
        decoration:InputDecoration(labelText:'今日盈亏 (¥)',errorText:_error)),
      TextField(controller:_assets,keyboardType:const TextInputType.numberWithOptions(decimal:true),
        decoration:const InputDecoration(labelText:'当前资产 (¥)')),
      TextField(controller:_note,decoration:const InputDecoration(labelText:'今日小结')),
      if(_error!=null) Text(_error!,style:const TextStyle(color:Colors.red)),
      const SizedBox(height:12),
      SizedBox(width:double.infinity,height:48,child:ElevatedButton(
        onPressed:()async{
          final p=double.tryParse(_profit.text.trim());
          final a=double.tryParse(_assets.text.trim());
          if(p==null||a==null){setState(()=>_error='请输入有效数字');return;}
          setState(()=>_error=null);
          await gs.addRecord(assets:a,profit:p,note:_note.text.trim());
          _profit.clear();_note.clear();
        },child:const Text('完成今日记录'))) ]));
  }
}
