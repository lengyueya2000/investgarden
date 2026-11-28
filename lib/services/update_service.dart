import 'dart:convert';

import 'package:http/http.dart' as http;

/// 来自 GitHub Release 的更新信息
class UpdateInfo {
  final String version;
  final String tagName;
  final String changelog;
  final String downloadUrl;
  final DateTime? publishedAt;

  const UpdateInfo({
    required this.version,
    required this.tagName,
    required this.changelog,
    required this.downloadUrl,
    this.publishedAt,
  });

  factory UpdateInfo.fromJson(Map<String, dynamic> json) {
    final tag = json['tag_name'] as String? ?? '';
    final assets = (json['assets'] as List<dynamic>? ?? <dynamic>[]);
    String download = '';
    for (final a in assets) {
      final name = (a['name'] as String? ?? '').toLowerCase();
      if (name.endsWith('.apk')) {
        download = a['browser_download_url'] as String? ?? '';
        break;
      }
    }
    if (download.isEmpty && assets.isNotEmpty) {
      download = assets.first['browser_download_url'] as String? ?? '';
    }
    return UpdateInfo(
      version: tag.replaceFirst(RegExp(r'^v'), ''),
      tagName: tag,
      changelog: json['body'] as String? ?? '',
      downloadUrl: download,
      publishedAt: json['published_at'] == null
          ? null
          : DateTime.tryParse(json['published_at'] as String),
    );
  }
}

enum UpdateCheckResult { available, upToDate, noSource, failed }

/// 通过 GitHub Releases API 检测最新版本的更新服务
class UpdateService {
  final String currentVersion;
  final String owner;
  final String repo;

  UpdateService({
    required this.currentVersion,
    required this.owner,
    required this.repo,
  });

  static const String appVersion = '1.1.1';
  static const String defaultOwner = 'lengyueya2000';
  static const String defaultRepo = 'investgarden';

  Future<(UpdateCheckResult, UpdateInfo?)> check() async {
    if (owner.isEmpty || repo.isEmpty) {
      return (UpdateCheckResult.noSource, null);
    }
    final url = Uri.parse(
        'https://api.github.com/repos/$owner/$repo/releases/latest');
    try {
      final response = await http.get(
        url,
        headers: {'Accept': 'application/vnd.github+json'},
      ).timeout(const Duration(seconds: 8));
      if (response.statusCode == 404) {
        // 仓库还没�?release
        return (UpdateCheckResult.upToDate, null);
      }
      if (response.statusCode != 200) {
        return (UpdateCheckResult.failed, null);
      }
      final data = jsonDecode(response.body) as Map<String, dynamic>;
      final info = UpdateInfo.fromJson(data);
      final result = isNewer(info.version)
          ? UpdateCheckResult.available
          : UpdateCheckResult.upToDate;
      return (result, info);
    } catch (_) {
      // 无网�?/ 不可达：静默降级，不打扰用户
      return (UpdateCheckResult.failed, null);
    }
  }

  /// 供测试与内部使用的版本比�?
  bool isNewer(String remoteVersion) {
    final cur = _parse(currentVersion);
    final remote = _parse(remoteVersion);
    for (int i = 0; i < 3; i++) {
      final a = i < cur.length ? cur[i] : 0;
      final b = i < remote.length ? remote[i] : 0;
      if (b > a) return true;
      if (b < a) return false;
    }
    return false;
  }

  List<int> _parse(String v) => v
      .split('.')
      .map((s) => int.tryParse(s.replaceAll(RegExp(r'[^0-9]'), '')) ?? 0)
      .toList();
}
