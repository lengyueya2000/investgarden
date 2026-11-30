import 'package:flutter_test/flutter_test.dart';
import 'package:investgarden/services/map_service.dart';
void main(){
  TestWidgetsFlutterBinding.ensureInitialized();
  test('解析35个要素含台湾与南海诸岛', () async {
    final cities=await loadCities();
    expect(cities.length,35);
    expect(cities.any((c)=>c.adcode=='710000'),true); // 台湾
    expect(cities.any((c)=>c.adcode=='100000'),true); // 南海诸岛
    expect(cities.any((c)=>c.adcode=='500000'),true); // 重庆
  });
}
