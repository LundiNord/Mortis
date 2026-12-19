import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
int a,b; a=b=3; b+=a=2;
        if(a==2){
            System.out.println("MARK1");
        }
        if(b==5){
            System.out.println("MARK2");
        }

    }
}
