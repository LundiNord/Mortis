public class Main {
    public static void main(String[] args) {
        B.total+=3;
        B b=new B();
        if(b.read()==3){
            System.out.println("MARK1");
        }
    }
}
class B{static int total; int read(){return total;}}
