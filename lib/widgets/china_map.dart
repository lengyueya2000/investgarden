import 'package:flutter/material.dart';
import '../models/city.dart';
import '../theme/tokens.dart';
class ChinaMap extends StatelessWidget {
  final List<City> cities;
  final Set<String> ownedCodes;
  final String? selectedCode;
  final ValueChanged<String>? onTap;
  final Size canvasSize;
  const ChinaMap({super.key, required this.cities, required this.ownedCodes,
    this.selectedCode, this.onTap, this.canvasSize=const Size(360,300)});
  @override
  Widget build(BuildContext context){
    return GestureDetector(
      onTapDown:(d){
        final x=d.localPosition.dx/canvasSize.width, y=d.localPosition.dy/canvasSize.height;
        for(final c in cities){
          for(final ring in c.rings){
            if(_hit(ring,x,y)){ onTap?.call(c.adcode); return; }
          }
        }
      },
      child: CustomPaint(size:canvasSize,
        painter:_MapPainter(cities,ownedCodes,selectedCode)),
    );
  }
  bool _hit(List<Offset> ring,double x,double y){
    bool inside=false;
    for(int i=0,j=ring.length-1;i<ring.length;j=i++){
      final a=ring[i],b=ring[j];
      if(((a.dy>y)!=(b.dy>y)) &&
         (x < (b.dx-a.dx)*(y-a.dy)/(b.dy-a.dy)+a.dx)) inside=!inside;
    }
    return inside;
  }
}
class _MapPainter extends CustomPainter {
  final List<City> cities; final Set<String> owned; final String? selected;
  _MapPainter(this.cities,this.owned,this.selected);
  @override
  void paint(Canvas canvas, Size size){
    for(final c in cities){
      final path=Path();
      for(final ring in c.rings){
        if(ring.isEmpty) continue;
        path.moveTo(ring.first.dx*size.width, ring.first.dy*size.height);
        for(final p in ring.skip(1)) path.lineTo(p.dx*size.width,p.dy*size.height);
        path.close();
      }
      final isOwned=owned.contains(c.adcode), isSel=c.adcode==selected;
      canvas.drawPath(path, Paint()
        ..color=isOwned?AppTokens.owned : (isSel?AppTokens.selected:AppTokens.enemy)
        ..style=PaintingStyle.fill);
      canvas.drawPath(path, Paint()
        ..color=(isSel?AppTokens.accent:AppTokens.border)
        ..style=PaintingStyle.stroke..strokeWidth=isSel?2.5:0.6);
      final tp=TextPainter(text:TextSpan(text:c.name,
        style:TextStyle(color:isOwned?Colors.white:Colors.white70,fontSize:9)),
        textDirection:TextDirection.ltr)..layout();
      tp.paint(canvas, Offset(c.center.dx*size.width-tp.width/2,
                              c.center.dy*size.height-tp.height/2));
    }
  }
  @override bool shouldRepaint(covariant _MapPainter old)=>
    old.owned!=owned || old.selected!=selected || old.cities!=cities;
}
