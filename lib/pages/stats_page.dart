import 'package:fl_chart/fl_chart.dart';
import 'package:flutter/material.dart';
import 'package:intl/intl.dart';
import 'package:provider/provider.dart';

import '../models/record.dart';
import '../state/app_state.dart';
import '../theme/tokens.dart';
import '../widgets/clay.dart';

class StatsPage extends StatelessWidget {
  const StatsPage({super.key});

  @override
  Widget build(BuildContext context) {
    final state = context.watch<AppState>();
    final dark = Theme.of(context).brightness == Brightness.dark;
    final fmt = NumberFormat('#,##0');
    final records = state.records;
    final monthly = records
        .where((r) =>
            r.date.year == DateTime.now().year &&
            r.date.month == DateTime.now().month)
        .fold(0.0, (s, r) => s + r.profit);

    return Scaffold(
      body: SafeArea(
        child: ListView(
          padding:
              const EdgeInsets.symmetric(horizontal: AppTokens.space16, vertical: 12),
          children: [
            ClayCard(
              dark: dark,
              raised: true,
              padding: const EdgeInsets.symmetric(vertical: AppTokens.space16),
              child: Row(
                mainAxisAlignment: MainAxisAlignment.spaceAround,
                children: [
                  _stat('¥${fmt.format(state.records.isEmpty ? 0 : state.records.first.assets)}',
                      '当前资产', dark ? AppTokens.amberDark : AppTokens.amber, dark),
                  _stat('¥${monthly >= 0 ? '+' : ''}${fmt.format(monthly)}',
                      '本月收益', dark ? AppTokens.greenDark : AppTokens.healGreen, dark),
                  _stat('${state.uniqueDays}', '记账天数',
                      dark ? AppTokens.amberDark : AppTokens.amber, dark),
                ],
              ),
            ),
            const SizedBox(height: AppTokens.space12),
            ClayCard(
              dark: dark,
              padding: const EdgeInsets.all(AppTokens.space12),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  SizedBox(
                    height: 180,
                    child: records.isEmpty
                        ? Center(
                            child: Text(
                              '记下第一笔，就能看到走势啦 🌱',
                              style: TextStyle(
                                color: dark
                                    ? AppTokens.darkMutedInk
                                    : AppTokens.mutedInk,
                                fontWeight: FontWeight.w700,
                              ),
                            ),
                          )
                        : LineChart(_lineData(records, dark)),
                  ),
                  const SizedBox(height: AppTokens.space8),
                  Row(
                    mainAxisAlignment: MainAxisAlignment.center,
                    children: [
                      Container(
                        width: 9,
                        height: 9,
                        decoration: const BoxDecoration(
                            color: AppTokens.amber, shape: BoxShape.circle),
                      ),
                      const SizedBox(width: 5),
                      Text(
                        '资产走势',
                        style: TextStyle(
                            fontSize: 10,
                            fontWeight: FontWeight.w800,
                            color: dark
                                ? AppTokens.darkMutedInk
                                : AppTokens.mutedInk),
                      ),
                    ],
                  ),
                ],
              ),
            ),
            const SizedBox(height: AppTokens.space16),
            Text(
              '最近记录',
              style: Theme.of(context).textTheme.titleMedium,
            ),
            const SizedBox(height: AppTokens.space8),
            if (records.isEmpty)
              ClayCard(
                dark: dark,
                child: Text(
                  '还没有记录，去今日页喂小狗吧 🐾',
                  style: TextStyle(
                      color: dark ? AppTokens.darkMutedInk : AppTokens.mutedInk,
                      fontWeight: FontWeight.w700),
                ),
              )
            else
              ...records.take(10).map((r) => _recordTile(r, dark)),
            const SizedBox(height: AppTokens.space24),
          ],
        ),
      ),
    );
  }

  Widget _stat(String value, String label, Color color, bool dark) {
    return Column(
      children: [
        Text(value,
            style: TextStyle(
                fontSize: 18, fontWeight: FontWeight.w900, color: color)),
        const SizedBox(height: 2),
        Text(label,
            style: TextStyle(
                fontSize: 10,
                fontWeight: FontWeight.w700,
                color: dark ? AppTokens.darkMutedInk : AppTokens.mutedInk)),
      ],
    );
  }

  Widget _recordTile(InvestmentRecord r, bool dark) {
    final date = DateFormat('M月d日').format(r.date);
    final note = r.note.isEmpty ? '记录' : r.note;
    final profit = r.profit;
    return Padding(
      padding: const EdgeInsets.only(bottom: AppTokens.space8),
      child: ClayCard(
        dark: dark,
        padding: const EdgeInsets.symmetric(
            horizontal: AppTokens.space12, vertical: AppTokens.space12),
        child: Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            Text(
              '$date · $note',
              style: TextStyle(
                  fontSize: 11,
                  fontWeight: FontWeight.w700,
                  color: dark ? AppTokens.darkInk : AppTokens.ink),
            ),
            Text(
              '${profit >= 0 ? '+' : ''}¥${profit.toStringAsFixed(0)}',
              style: TextStyle(
                  fontSize: 12,
                  fontWeight: FontWeight.w900,
                  color: profit > 0
                      ? (dark ? AppTokens.greenDark : AppTokens.healGreen)
                      : (dark ? AppTokens.darkMutedInk : AppTokens.mutedInk)),
            ),
          ],
        ),
      ),
    );
  }

  LineChartData _lineData(List<InvestmentRecord> records, bool dark) {
    final reversed = records.reversed.toList();
    final spots = <FlSpot>[];
    for (int i = 0; i < reversed.length; i++) {
      final r = reversed[i];
      spots.add(FlSpot(i.toDouble(), r.assets / 1000));
    }
    final lineColor = dark ? const Color(0xFFFBBF24) : AppTokens.amber;
    return LineChartData(
      gridData: FlGridData(
        show: true,
        drawVerticalLine: false,
        getDrawingHorizontalLine: (_) =>
            FlLine(color: dark ? AppTokens.darkBorder : const Color(0xFFF1E4CC)),
      ),
      titlesData: FlTitlesData(
        leftTitles: const AxisTitles(sideTitles: SideTitles(showTitles: false)),
        topTitles: const AxisTitles(sideTitles: SideTitles(showTitles: false)),
        rightTitles: const AxisTitles(sideTitles: SideTitles(showTitles: false)),
        bottomTitles: AxisTitles(
          sideTitles: SideTitles(
            showTitles: true,
            getTitlesWidget: (v, meta) {
              final idx = v.toInt();
              if (idx < 0 || idx >= reversed.length) return const SizedBox.shrink();
              final r = reversed[idx];
              return Padding(
                padding: const EdgeInsets.only(top: 6),
                child: Text(
                  DateFormat('d日').format(r.date),
                  style: TextStyle(
                      fontSize: 9,
                      color: dark ? AppTokens.darkMutedInk : AppTokens.mutedInk),
                ),
              );
            },
          ),
        ),
      ),
      borderData: FlBorderData(show: false),
      lineBarsData: [
        LineChartBarData(
          spots: spots,
          isCurved: true,
          color: lineColor,
          barWidth: 3.5,
          dotData: FlDotData(
            show: true,
            getDotPainter: (_, _, _, _) => FlDotCirclePainter(
              radius: 4,
              color: dark ? AppTokens.darkCard : Colors.white,
              strokeWidth: 2.5,
              strokeColor: lineColor,
            ),
          ),
          belowBarData: BarAreaData(
            show: true,
            color: lineColor.withValues(alpha: 0.18),
          ),
        ),
      ],
      minY: 0,
      maxY: spots.isEmpty
          ? 1
          : spots.map((s) => s.y).reduce((a, b) => a > b ? a : b) * 1.15 + 1,
    );
  }
}
