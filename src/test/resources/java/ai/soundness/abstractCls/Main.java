public class Main {
    public static void main(String[] args) {
        A a=new A1();
        if(a.run()==3){
            System.out.println("MARK1");
        }
    }
}
abstract class A{abstract int f(); int run(){return f()+1;}}
class A1 extends A{int f(){return 2;}}
