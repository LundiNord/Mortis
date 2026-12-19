import java.util.*;
import java.util.function.*;
public class Main {
static int n;
    public static void main(String[] args) throws Exception {
int d=switch(args.length){ case 0 -> { n=4; yield 1; } case 1 -> 2; default -> 3; };
        if(n==4){
            System.out.println("MARK1");
        }
        if(d==2){
            System.out.println("MARK2");
        }
        if(d==3){
            System.out.println("MARK3");
        }

    }
}
