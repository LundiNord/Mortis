import java.util.*;
import java.util.function.*;
public class Main {
static int f(int x){ if(x>3){
 System.out.println("MARK3");
 return 1; } 
 System.out.println("MARK4");
 return 0; }
    public static void main(String[] args) throws Exception {
int a=f(1); int b=f(5);
        if(a==0){
            System.out.println("MARK1");
        }
        if(b==1){
            System.out.println("MARK2");
        }

    }
}
