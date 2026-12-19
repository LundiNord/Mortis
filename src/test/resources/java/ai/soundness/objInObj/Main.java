public class Main {
    public static void main(String[] args) {
        B b=new B();
        D d=new D(b);
        d.poke();
        if(b.v==3){
            System.out.println("MARK1");
        }
    }
}
class B{int v;}
class D{B b; D(B b){this.b=b;} void poke(){b.v=3;}}
