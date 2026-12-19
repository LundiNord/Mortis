public class Main {
    public static void main(String[] args) {
        Q a=new Q(1);
        Q b=new Q(1);
        if(a.equals(b)){
            System.out.println("MARK1");
        }
        if(a!=b){
            System.out.println("MARK2");
        }
    }
}
class Q{int v; Q(int v){this.v=v;} public boolean equals(Object o){return true;}}
