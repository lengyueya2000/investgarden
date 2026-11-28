import 'package:flutter/material.dart';

/// 设计令牌 —— 黏土风 (Claymorphism) + 温暖治愈配色
/// 来源：ui-ux-pro-max 设计系统分析（warm healing cozy gamification）
class AppTokens {
  AppTokens._();

  // ---- 颜色（亮色）----
  static const Color cream = Color(0xFFFFFBEB);
  static const Color amber = Color(0xFFD97706);
  static const Color honey = Color(0xFFF59E0B);
  static const Color healGreen = Color(0xFF059669);
  static const Color card = Color(0xFFFFFFFF);
  static const Color ink = Color(0xFF0F172A);
  static const Color muted = Color(0xFFFCF6F0);
  static const Color mutedInk = Color(0xFF475569);
  static const Color border = Color(0xFFFAEEE1);
  static const Color danger = Color(0xFFDC2626);

  // ---- 颜色（暗色：暖炭灰，非纯黑）----
  static const Color darkBg = Color(0xFF1F1B16);
  static const Color darkCard = Color(0xFF2B2620);
  static const Color darkBorder = Color(0xFF3A332B);
  static const Color darkInk = Color(0xFFFFFBEB);
  static const Color darkMutedInk = Color(0xFFC9BEB0);
  static const Color amberDark = Color(0xFFFBBF24);
  static const Color greenDark = Color(0xFF34D399);

  // ---- 圆角 ----
  static const double radiusSm = 14;
  static const double radiusMd = 20;
  static const double radiusLg = 28;
  static const double radiusPill = 999;

  // ---- 间距（4/8dp 节奏）----
  static const double space4 = 4;
  static const double space8 = 8;
  static const double space12 = 12;
  static const double space16 = 16;
  static const double space24 = 24;
  static const double space32 = 32;

  // ---- 图标尺寸令牌 ----
  static const double iconSm = 20;
  static const double iconMd = 24;
  static const double iconLg = 28;

  // ---- 动效时长 ----
  static const Duration press = Duration(milliseconds: 200);
  static const Duration stagger = Duration(milliseconds: 60);
  static const Duration celebrate = Duration(milliseconds: 1300);

  // ---- 黏土阴影：内 + 外双重柔和阴影 ----
  static List<BoxShadow> clayShadow({required bool dark, bool raised = false}) {
    if (dark) {
      return [
        BoxShadow(
          color: Colors.black.withValues(alpha: raised ? 0.45 : 0.30),
          offset: Offset(0, raised ? 10 : 6),
          blurRadius: raised ? 22 : 16,
        ),
        BoxShadow(
          color: Colors.white.withValues(alpha: 0.05),
          offset: const Offset(-3, -3),
          blurRadius: 8,
        ),
      ];
    }
    return [
      BoxShadow(
        color: const Color(0xFFD6C7A8).withValues(alpha: raised ? 0.65 : 0.45),
        offset: Offset(0, raised ? 10 : 6),
        blurRadius: raised ? 22 : 16,
      ),
      BoxShadow(
        color: Colors.white.withValues(alpha: 0.9),
        offset: const Offset(-4, -4),
        blurRadius: 10,
      ),
    ];
  }

  static Border clayBorder({required bool dark}) => Border.all(
        color: dark ? darkBorder : border,
        width: 3,
      );

  static ThemeData lightTheme() => _base(Brightness.light);
  static ThemeData darkTheme() => _base(Brightness.dark);

  static ThemeData _base(Brightness b) {
    final dark = b == Brightness.dark;
    final bg = dark ? darkBg : cream;
    final surface = dark ? darkCard : card;
    final primary = dark ? amberDark : amber;
    final onSurface = dark ? darkInk : ink;
    final mutedInk = dark ? darkMutedInk : AppTokens.mutedInk;

    return ThemeData(
      useMaterial3: true,
      brightness: b,
      colorScheme: ColorScheme(
        brightness: b,
        primary: primary,
        onPrimary: dark ? ink : Colors.white,
        secondary: dark ? greenDark : healGreen,
        onSecondary: Colors.white,
        error: danger,
        onError: Colors.white,
        surface: surface,
        onSurface: onSurface,
        surfaceContainerHighest: dark ? darkCard : muted,
        outline: dark ? darkBorder : border,
      ),
      scaffoldBackgroundColor: bg,
      fontFamily: 'Nunito',
      appBarTheme: AppBarTheme(
        backgroundColor: bg,
        foregroundColor: onSurface,
        elevation: 0,
        centerTitle: true,
        titleTextStyle: TextStyle(
          fontSize: 20,
          fontWeight: FontWeight.w800,
          color: onSurface,
          letterSpacing: 0.5,
        ),
      ),
      bottomNavigationBarTheme: BottomNavigationBarThemeData(
        backgroundColor: surface,
        selectedItemColor: primary,
        unselectedItemColor: mutedInk,
        type: BottomNavigationBarType.fixed,
        elevation: 0,
      ),
      elevatedButtonTheme: ElevatedButtonThemeData(
        style: ElevatedButton.styleFrom(
          backgroundColor: primary,
          foregroundColor: dark ? ink : Colors.white,
          minimumSize: const Size(double.infinity, 54),
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(radiusMd),
          ),
          textStyle: const TextStyle(fontSize: 17, fontWeight: FontWeight.w800),
          elevation: 0,
        ),
      ),
      inputDecorationTheme: InputDecorationTheme(
        filled: true,
        fillColor: dark ? darkCard : muted,
        contentPadding:
            const EdgeInsets.symmetric(horizontal: space16, vertical: space16),
        border: OutlineInputBorder(
          borderRadius: BorderRadius.circular(radiusMd),
          borderSide: BorderSide(color: dark ? darkBorder : border, width: 2),
        ),
        enabledBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(radiusMd),
          borderSide: BorderSide(color: dark ? darkBorder : border, width: 2),
        ),
        focusedBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(radiusMd),
          borderSide: BorderSide(color: primary, width: 3),
        ),
        labelStyle: TextStyle(color: mutedInk, fontWeight: FontWeight.w600),
      ),
      textTheme: TextTheme(
        headlineLarge: TextStyle(
            fontSize: 30, fontWeight: FontWeight.w800, color: onSurface),
        headlineMedium: TextStyle(
            fontSize: 24, fontWeight: FontWeight.w800, color: onSurface),
        titleLarge:
            TextStyle(fontSize: 20, fontWeight: FontWeight.w800, color: onSurface),
        titleMedium:
            TextStyle(fontSize: 16, fontWeight: FontWeight.w700, color: onSurface),
        bodyLarge: TextStyle(fontSize: 15, color: onSurface, height: 1.4),
        bodyMedium: TextStyle(fontSize: 13, color: mutedInk, height: 1.4),
      ),
    );
  }
}
