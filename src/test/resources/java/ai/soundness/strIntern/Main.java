import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
String a=new String("x"); String b="x";
        if(a!=b){
            System.out.println("MARK1");
        }
        if(a.equals(b)){
            System.out.println("MARK2");
        }
        if(a.intern()==b){
            System.out.println("MARK3");
        }

    }
}
