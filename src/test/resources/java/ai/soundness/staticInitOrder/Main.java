import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
        if(A.x==0){
            System.out.println("MARK1");
        }
        if(A.y==5){
            System.out.println("MARK2");
        }
        if(A.z==1){
            System.out.println("MARK3");
        }

    }
}
class A{ static int z; static A a=new A(); static int x=0; static int y=5; A(){ x++; z++; } }