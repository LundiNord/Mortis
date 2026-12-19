import java.util.*;
import java.util.function.*;
public class Main {
static int f(int x){ switch(x){ case 0: return 5; case 1: return 6; } return 7; }
    public static void main(String[] args) throws Exception {
        if(f(args.length)==5){
            System.out.println("MARK1");
        }
        if(f(args.length)==6){
            System.out.println("MARK2");
        }
        if(f(args.length)==7){
            System.out.println("MARK3");
        }

    }
}
