import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
try { throw new RuntimeException("boom"); } catch(RuntimeException e){
        if(e.getMessage().equals("boom")){
            System.out.println("MARK1");
        }
        if(e.getMessage()!=null){
            System.out.println("MARK2");
        }
 }
    }
}
