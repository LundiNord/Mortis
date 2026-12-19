import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
long a=Integer.MAX_VALUE; a++; int b=Integer.MAX_VALUE; b++; long c=Integer.MAX_VALUE*2;
        if(a==2147483648L){
            System.out.println("MARK1");
        }
        if(b<0){
            System.out.println("MARK2");
        }
        if(c==-2){
            System.out.println("MARK3");
        }

    }
}
