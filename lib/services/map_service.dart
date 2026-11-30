import 'dart:convert';
import 'dart:ui' show Offset;
import 'package:flutter/services.dart' show rootBundle;
import '../models/city.dart';
Future<List<City>> loadCities({String asset='assets/geo/china_provinces.geojson'}) async {
  final raw=jsonDecode(await rootBundle.loadString(asset)) as Map<String,dynamic>;
  final feats=raw['features'] as List;
  // Normalize each feature's geometry to a list of polygons, each a list of
  // rings, each a list of [lng,lat] points. In this dataset both "Polygon"
  // and "MultiPolygon" coordinates carry the same nested [poly][ring][pt]
  // shape, so treat them uniformly (no extra wrapping for Polygon).
  List<List<List<dynamic>>> polygonsOf(Map g) => (g['coordinates'] as List)
    .map((poly)=>(poly as List).cast<List<dynamic>>()).toList();
  double minX=1e9,maxX=-1e9,minY=1e9,maxY=-1e9;
  for(final f in feats){
    final g=(f as Map)['geometry'] as Map;
    for(final poly in polygonsOf(g)){
      for(final ring in poly){
        for(final pt in ring){
          final x=(pt[0] as num).toDouble(), y=(pt[1] as num).toDouble();
          if(x<minX)minX=x; if(x>maxX)maxX=x; if(y<minY)minY=y; if(y>maxY)maxY=y;
        }
      }
    }
  }
  final spanX=maxX-minX, spanY=maxY-minY;
  Offset proj(List pt)=>Offset(((pt[0] as num).toDouble()-minX)/spanX,
                               1-((pt[1] as num).toDouble()-minY)/spanY);
  return feats.map((f){
    final props=(f as Map)['properties'] as Map;
    final g=f['geometry'] as Map;
    final rings=<List<Offset>>[];
    for(final poly in polygonsOf(g)){
      final outer=poly.first;
      rings.add(outer.map((pt)=>proj(pt as List)).toList());
    }
    final c=props['center'] as List? ?? [105.0,36.0];
    return City(adcode:props['adcode'].toString(), name:props['name'] as String,
      center:proj(c), rings:rings);
  }).toList();
}
