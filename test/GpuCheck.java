package mooncake;

import org.lwjgl.opengl.GL;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL33C.*;

// Standalone smoke test. Only the test forces completion, never the recorder.
public class GpuCheck {
    public static void main(String[] args) {
        if(!glfwInit()) throw new IllegalStateException("GLFW unavailable");
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
        long window=glfwCreateWindow(64,64,"Mooncake test",0,0);
        if(window==0) throw new IllegalStateException("GL unavailable");
        try {
            glfwMakeContextCurrent(window);
            GL.createCapabilities();
            System.out.println(glGetString(GL_RENDERER)+" "+glGetString(GL_VERSION));
            Run r=new Run("gpu",1);
            GpuTimer timer=new GpuTimer(true);
            for(int i=0;i<96;i++){
                timer.begin(i);
                glClearColor(i/96f,0,0,1);
                glClear(GL_COLOR_BUFFER_BIT);
                timer.end();
                if(i%32==31){glFinish();timer.poll(r);}
            }
            timer.close(r);
            long samples=java.util.Arrays.stream(r.gpu).filter(t->t>0).count();
            System.out.println("GPU samples: "+samples);
            if(samples==0 || glGetError()!=GL_NO_ERROR) throw new AssertionError();
        } finally {
            glfwDestroyWindow(window);
            glfwTerminate();
        }
    }
}
