import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
int s=0; try(R a=new R("a"); R b=new R("b")){ s=1; throw new RuntimeException(); } catch(RuntimeException e){ s=R.log.equals("ba")?5:6; }
        if(s==5){
            System.out.println("MARK1");
        }

    }
}
class R implements AutoCloseable{ static String log=""; String n; R(String n){ this.n=n; } public void close(){ log+=n; } }