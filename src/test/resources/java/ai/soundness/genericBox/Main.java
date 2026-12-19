public class Main {
    public static void main(String[] args) {
        X<Integer> x=new X<>();
        x.set(4);
        if(x.get()==4){
            System.out.println("MARK1");
        }
    }
}
class X<T>{T v; void set(T t){v=t;} T get(){return v;}}
