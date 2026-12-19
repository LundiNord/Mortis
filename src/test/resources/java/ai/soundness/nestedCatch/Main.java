import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
int s=0; try { try { throw new IllegalStateException("a"); } catch(IllegalArgumentException e){ s=1; } finally { s+=5; } } catch(RuntimeException e){ s+=100; }
        if(s==105){
            System.out.println("MARK1");
        }

    }
}
