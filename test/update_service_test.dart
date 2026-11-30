import 'package:flutter_test/flutter_test.dart';
import 'package:investgarden/services/update_service.dart';
void main(){
  test('isNewer 数字前缀',(){
    expect(isNewer('v1.0.1','1.0.0'),true);
    expect(isNewer('V1.1.0','1.0.9'),true);
    expect(isNewer('1.0.0','1.0.0'),false);
    expect(isNewer('0.9.9','1.0.0'),false);
    expect(isNewer('1.0.0-beta','1.0.0'),false);
  });
}
