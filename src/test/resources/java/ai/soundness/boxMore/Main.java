public class Main {
    public static void main(String[] args) {
        Integer a=100;
        Integer b=100;
        if(a==b){
            System.out.println("MARK1");
        }
        Long c=1000L;
        Long d=1000L;
        if(c!=d){
            System.out.println("MARK2");
        }
        int e=1000;
        Integer f=1000;
        if(e==f){
            System.out.println("MARK3");
        }
        Integer g=f;
        if(g==f){
            System.out.println("MARK4");
        }
        java.util.List<Integer> l=new java.util.ArrayList<>();
        l.add(500);
        l.add(500);
        if(l.get(0)!=l.get(1)){
            System.out.println("MARK5");
        }
    }
}
