import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
Box<Integer> b=new Box<>(3); b.set(b.get()+1);
        if(b.get()==4){
            System.out.println("MARK1");
        }
        if(b.max(9)==9){
            System.out.println("MARK2");
        }

    }
}
class Box<T extends Comparable<T>>{ T v; Box(T v){ this.v=v; } T get(){ return v; } void set(T x){ v=x; } T max(T o){ return v.compareTo(o)>0?v:o; } }