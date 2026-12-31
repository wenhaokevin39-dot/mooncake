package mooncake;

import org.lwjgl.opengl.GL;
import static org.lwjgl.opengl.GL33C.*;

// Timestamp pairs avoid nesting GL_TIME_ELAPSED with Minecraft's own profiler.
final class GpuTimer {
    private static final int N = 32;
    private final int[] a = new int[N], b = new int[N], frame = new int[N];
    private int head, count;
    private boolean open;
    private final boolean enabled;

    GpuTimer(boolean requested) {
        enabled = requested && GL.getCapabilities().OpenGL33
            && glGetQueryi(GL_TIMESTAMP, GL_QUERY_COUNTER_BITS) > 0;
        if (enabled) for (int i=0; i<N; i++) {
            a[i]=glGenQueries();
            b[i]=glGenQueries();
        }
    }

    void begin(int index) {
        if (!enabled || count==N || open) return;
        int slot=(head+count)%N;
        frame[slot]=index;
        glQueryCounter(a[slot], GL_TIMESTAMP);
        open=true;
    }

    void end() {
        if (!open) return;
        glQueryCounter(b[(head+count)%N], GL_TIMESTAMP);
        count++;
        open=false;
    }

    void poll(Run r) {
        while (count>0) {
            if (glGetQueryObjecti(b[head], GL_QUERY_RESULT_AVAILABLE)==0 ||
                glGetQueryObjecti(a[head], GL_QUERY_RESULT_AVAILABLE)==0) break;
            long dt=glGetQueryObjectui64(b[head], GL_QUERY_RESULT)
                   -glGetQueryObjectui64(a[head], GL_QUERY_RESULT);
            if (dt>0) r.gpu[frame[head]]=dt;
            head=(head+1)%N;
            count--;
        }
    }

    void close(Run r) {
        poll(r);
        if (enabled) for (int i=0; i<N; i++) {
            glDeleteQueries(a[i]);
            glDeleteQueries(b[i]);
        }
    }
}
