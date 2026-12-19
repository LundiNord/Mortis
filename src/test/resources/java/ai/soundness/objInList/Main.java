public class Main {
    public static void main(String[] args) {
        java.util.List<B> a=new java.util.ArrayList<>();
        B b=new B();
        a.add(b);
        a.get(0).v=3;
        if(b.v==3){
            System.out.println("MARK1");
        }
    }
}
class B{int v;}
