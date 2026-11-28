// Web 端：使用 dart:js_interop 打开外部链接
import 'dart:js_interop';

@JS('window.open')
external void _windowOpen(String url, String target);

Future<void> openExternalUrl(String url) async {
  _windowOpen(url, '_blank');
}
