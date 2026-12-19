import java.util.*;
import java.util.function.*;
public class Main {
static int f(int x){ return f(x+1)+1; }
    public static void main(String[] args) throws Exception {
int s=0; try { f(0); } catch(StackOverflowError e){ s=2; }
        if(s==2){
            System.out.println("MARK1");
        }

    }
}
