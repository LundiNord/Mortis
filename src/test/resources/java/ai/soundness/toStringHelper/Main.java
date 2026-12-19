public class Main {
    public static void main(String[] args) {
        System.out.println(new Z());
    }
}
class Z{int n=3; String text(){
        if(n==3){
            System.out.println("MARK1");
        }
        return "t";
    } public String toString(){return text();}}
