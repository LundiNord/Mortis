public class Main {
    public static void main(String[] args) {
        B[] a=new B[2];
        B b=new B();
        a[0]=b;
        b.v=3;
        if(a[0].v==3){
            System.out.println("MARK1");
        }
        if(a[1]==null){
            System.out.println("MARK2");
        }
    }
}
class B{int v;}
