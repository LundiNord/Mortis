import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
I i=()->5;
        if(i.g()==6){
            System.out.println("MARK1");
        }

    }
}
interface I{ int f(); default int g(){ return f()+1; } }