import 'package:flutter/material.dart';
class AppTokens {
  static const green=Color(0xFF15803D), gold=Color(0xFFD97706);
  static const bgDark=Color(0xFF0F172A), cardDark=Color(0xFF192134);
  static const owned=green, enemy=Color(0xFF475569), selected=gold;
  static const accent=gold, border=Color(0x22FFFFFF), destructive=Color(0xFFDC2626);
  static ThemeData theme(bool dark)=>ThemeData(
    useMaterial3:true,
    colorScheme:ColorScheme.fromSeed(seedColor:green,
      brightness:dark?Brightness.dark:Brightness.light),
    scaffoldBackgroundColor:dark?bgDark:const Color(0xFFFFF8EB),
  );
}
