import 'dart:ui' show Offset;
class City {
  final String adcode;
  final String name;
  final Offset center;
  final List<List<Offset>> rings;
  City({required this.adcode, required this.name, required this.center,
    required this.rings});
}
