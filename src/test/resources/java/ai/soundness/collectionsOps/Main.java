public class Main {
    public static void main(String[] args) {
        java.util.List<Integer> l=new java.util.ArrayList<>();
        java.util.Collections.addAll(l,1,2,3);
        if(l.size()==3){
            System.out.println("MARK1");
        }
        java.util.Collections.reverse(l);
        if(l.get(0)==3){
            System.out.println("MARK2");
        }
        java.util.Collections.swap(l,0,1);
        if(l.get(0)==2){
            System.out.println("MARK3");
        }
        l.removeIf(x->x==2);
        if(l.size()==2){
            System.out.println("MARK4");
        }
        l.sort(null);
        if(l.get(0)==1){
            System.out.println("MARK5");
        }
    }
}
