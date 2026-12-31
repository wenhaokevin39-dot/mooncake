import java.nio.file.*;
import java.util.regex.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

public class Targets {
    public static void main(String[] args)throws Exception{
        int count=0;
        try(var files=Files.list(Path.of(args[0]))){
            for(Path path:files.filter(p->p.toString().endsWith(".java")).toList()){
                String src=Files.readString(path);
                var owner=Pattern.compile("@Mixin\\((?:value=|targets=\")([\\w.]+?)(?:\\.class,|\",)").matcher(src);
                if(!owner.find())throw new AssertionError(path);
                String cls=owner.group(1).replace("BufferBuilder.RenderedBuffer","BufferBuilder$RenderedBuffer");
                try(var stream=Targets.class.getResourceAsStream("/"+cls.replace('.','/')+".class")){
                    if(stream==null&&src.contains("@Pseudo"))continue;
                    ClassNode node=new ClassNode();
                    new ClassReader(stream).accept(node,ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
                    var methods=Pattern.compile("@Inject\\(method=\"([^\"]+)\"(.*?)private void [^(]+\\(([^)]*)\\)",Pattern.DOTALL).matcher(src);
                    while(methods.find()){
                        String key=methods.group(1);
                        var matches=node.methods.stream().filter(m->key.equals(m.name)||key.equals(m.name+m.desc)).toList();
                        if(matches.size()!=1)throw new AssertionError(cls+" "+key+" matches="+matches.size());
                        MethodNode m=matches.get(0);
                        if((m.access&Opcodes.ACC_STATIC)!=0 || m.desc.endsWith(")V")==methods.group(3).contains("Returnable"))throw new AssertionError(key+" "+m.desc);
                        var target=Pattern.compile("target=\"([^\"]+)\"").matcher(methods.group(2));
                        if(target.find()){
                            int hits=0;
                            for(var ins:m.instructions)if(ins instanceof MethodInsnNode mi && target.group(1).equals("L"+mi.owner+";"+mi.name+mi.desc))hits++;
                            if(hits!=1)throw new AssertionError(cls+" "+key+" "+target.group(1)+" hits="+hits);
                        }
                        count++;
                    }
                }
            }
        }
        System.out.println("Verified "+count+" callback targets against local jars");
        if(count<90)throw new AssertionError(count);
    }
}
