public class Main {
    public static void main(String[] args) {
        java.util.List<Sh> l=new java.util.ArrayList<>();
        l.add(new Sq());
        l.add(new Ci());
        int n=0;
        for(Sh s:l){
            n+=s.a();
        }
        if(n==7){
            System.out.println("MARK1");
        }
    }
}
interface Sh{int a();}
class Sq implements Sh{public int a(){
        System.out.println("MARK2");
        return 4;
}}
class Ci implements Sh{public int a(){
        System.out.println("MARK3");
        return 3;
}}
