public class Main {
    public static void main(String[] args) {
        B a=new B();
        B b=new B();
        if(!a.equals(b)){
            System.out.println("MARK1");
        }
        if(a.equals(a)){
            System.out.println("MARK2");
        }
        if(a!=b){
            System.out.println("MARK3");
        }
    }
}
class B{}
