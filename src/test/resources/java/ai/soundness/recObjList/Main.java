import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
T t=new T(1); t.add(new T(2)); t.add(new T(3));
        if(t.sum()==6){
            System.out.println("MARK1");
        }
        if(t.kids.get(0).v==2){
            System.out.println("MARK2");
        }

    }
}
class T{ int v; List<T> kids=new ArrayList<>(); T(int v){ this.v=v; } void add(T c){ kids.add(c); } int sum(){ int s=v; for(T k:kids) s+=k.sum(); return s; } }