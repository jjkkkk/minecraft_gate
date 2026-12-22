import java.lang.classfile.*;
import java.lang.constant.*;
import java.nio.file.*;
class PatchTree{
 public static void main(String[] args)throws Exception{
  var cf=ClassFile.of();var file=Path.of(args[0]);var model=cf.parse(file);
  var target=model.methods().stream().filter(m->m.methodName().equalsString("onBlockBreak")).findFirst().orElseThrow();
  var bytes=cf.transformClass(model,ClassTransform.transformingMethodBodies(m->m.methodName().equalsString("onBlockBreak"),new CodeTransform(){
   public void atStart(CodeBuilder b){
    b.aload(1).invokestatic(ClassDesc.of("dev.timca.customenchants.command.MiningGesture"),"skipTree",MethodTypeDesc.ofDescriptor("(Lorg/bukkit/event/block/BlockBreakEvent;)Z")).ifThen(x->x.return_());
   }
   public void accept(CodeBuilder b,CodeElement e){b.with(e);}
  }));
  Files.write(file,bytes);
 }
}
