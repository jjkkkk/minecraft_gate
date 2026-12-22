package gate;
import java.nio.file.*;
import java.time.*;
import java.util.zip.*;
import java.io.*;
final class Diagnostics {
    private static Path dir;
    private static String version;
    static void install(Gate gate){
        dir=gate.getDataFolder().toPath().resolve("diagnostics");
        version=gate.getPluginMeta().getVersion();
        record("시작",null);
        gate.getCommand("게이트진단").setExecutor((sender,cmd,label,args)->{
            if(!sender.isOp())return true;
            record("내보내기",null);
            try(var zip=new ZipOutputStream(Files.newOutputStream(dir.resolve("report.zip")))){
                for(String name:new String[]{"events.log","previous.log"}){
                    var p=dir.resolve(name);
                    if(!Files.exists(p))continue;
                    zip.putNextEntry(new ZipEntry(name));Files.copy(p,zip);zip.closeEntry();
                }
                sender.sendMessage("진단 저장 · plugins/CharacterGate/diagnostics/report.zip");
            }catch(IOException ex){sender.sendMessage("진단 파일 저장 실패");}
            return true;
        });
    }
    static synchronized void record(String stage,Exception problem){
        if(dir==null)return;
        try{
            Files.createDirectories(dir);
            Path file=dir.resolve("events.log"),prev=dir.resolve("previous.log");
            for(String name:new String[]{"previous.log","events.log","report.zip"}){
                Path p=dir.resolve(name);
                if(Files.exists(p)&&Files.getLastModifiedTime(p).toInstant().isBefore(Instant.now().minus(Duration.ofDays(14))))Files.delete(p);
            }
            if(Files.exists(file)&&Files.size(file)>=524288)Files.move(file,prev,StandardCopyOption.REPLACE_EXISTING);
            Throwable cause=problem;
            for(int i=0;i<8&&cause!=null&&cause.getCause()!=null;i++)cause=cause.getCause();
            String detail=cause==null?"정상":cause.getClass().getSimpleName();
            if(cause!=null)for(var frame:cause.getStackTrace())if(frame.getClassName().startsWith("gate.")){detail+=" "+frame.getMethodName()+"#"+frame.getLineNumber();break;}
            Files.writeString(file,Instant.now()+" "+version+" "+stage+" "+detail+"\n",StandardOpenOption.CREATE,StandardOpenOption.APPEND);
        }catch(IOException ignored){}
    }
}
