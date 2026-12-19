import java.util.*;
import java.util.function.*;
public class Main {
static int f(int x){ return 1; } static int f(long x){ return 2; } static int f(Object x){ return 3; } static int f(String x){ return 4; }
    public static void main(String[] args) throws Exception {
        if(f(1)==1){
            System.out.println("MARK1");
        }
        if(f(1L)==2){
            System.out.println("MARK2");
        }
        if(f(Integer.valueOf(1))==3){
            System.out.println("MARK3");
        }
        if(f("a")==4){
            System.out.println("MARK4");
        }
        if(f('a')==1){
            System.out.println("MARK5");
        }

    }
}
