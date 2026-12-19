public class Main {
    public static void main(String[] args) {
        E e=new E();
        e.go();
        if(e.v==6){
            System.out.println("MARK1");
        }
    }
}
class E{int v; void go(){new F(this).hit();}}
class F{E e; F(E e){this.e=e;} void hit(){e.v=6;}}
