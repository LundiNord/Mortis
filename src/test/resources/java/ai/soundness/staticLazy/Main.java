public class Main {
    public static void main(String[] args) {
        if(Sg.get().v==1){
            System.out.println("MARK1");
        }
        Sg.get().v=2;
        if(Sg.get().v==2){
            System.out.println("MARK2");
        }
    }
}
class Sg{static Sg i; int v=1; static Sg get(){
        if(i==null){
            i=new Sg();
        }
        return i;
}}
