import 'package:flutter/services.dart';

/// 打开外部链接（移动端）：通过平台通道，宿主可按需实现
Future<void> openExternalUrl(String url) async {
  try {
    await const MethodChannel('investgarden/links')
        .invokeMethod<void>('open', {'url': url});
  } on MissingPluginException {
    // 宿主未实现时静默忽略；正式发版可在原生侧补充打开浏览器逻辑
  } on PlatformException {
    // 忽略
  }
}
