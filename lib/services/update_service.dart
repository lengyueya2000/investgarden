import 'dart:convert';
import 'package:http/http.dart' as http;
enum UpdateCheckResult{available,upToDate,noSource,failed}
class UpdateInfo{
  final String version; final String url;
  UpdateInfo({required this.version,required this.url});
}
bool isNewer(String tag,String current){
  List<int> parse(String s){
    final m=RegExp(r'(\d+(?:\.\d+)*)').firstMatch(s);
    if(m==null) return [0];
    return m.group(1)!.split('.').map((e)=>int.tryParse(e)??0).toList();
  }
  final a=parse(tag), b=parse(current);
  for(int i=0;i<(a.length>b.length?a.length:b.length);i++){
    final x=i<a.length?a[i]:0, y=i<b.length?b[i]:0;
    if(x!=y) return x>y;
  }
  return false;
}
class UpdateService{
  static const appVersion='3.0.0';
  final String owner,repo;
  UpdateService({required this.owner,required this.repo});
  Future<(UpdateCheckResult,UpdateInfo?)> check() async{
    if(!RegExp(r'^[A-Za-z0-9_.-]+$').hasMatch(owner)||!RegExp(r'^[A-Za-z0-9_.-]+$').hasMatch(repo))
      return (UpdateCheckResult.noSource,null);
    try{
      final r=await http.get(Uri.parse(
        'https://api.github.com/repos/$owner/$repo/releases/latest'));
      if(r.statusCode==404) return (UpdateCheckResult.noSource,null);
      if(r.statusCode!=200) return (UpdateCheckResult.failed,null);
      final j=jsonDecode(r.body) as Map<String,dynamic>;
      final tag=j['tag_name'] as String? ?? '';
      final ver=tag.replaceFirst(RegExp(r'^[vV]'),'');
      final assets=j['assets'] as List? ?? [];
      final apk=assets.cast<Map<String,dynamic>>().firstWhere(
        (a)=>(a['name'] as String?)?.toLowerCase().endsWith('.apk') ?? false,
        orElse:()=>{});
      if(apk.isEmpty) return (UpdateCheckResult.failed,null);
      if(isNewer(ver,appVersion))
        return (UpdateCheckResult.available,UpdateInfo(version:ver,url:apk['browser_download_url'] as String));
      return (UpdateCheckResult.upToDate,null);
    }catch(_){ return (UpdateCheckResult.failed,null); }
  }
}
