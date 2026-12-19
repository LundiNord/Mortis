import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
try { try { throw new RuntimeException("in"); } catch(RuntimeException e){ throw new IllegalStateException(e); } } catch(IllegalStateException e){
        if(e.getCause()!=null){
            System.out.println("MARK1");
        }
 }
    }
}
